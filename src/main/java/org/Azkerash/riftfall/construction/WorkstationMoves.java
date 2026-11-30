package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.*;

/** A workstation is carried once, with its contents and profession claim, never copied. */
@EventBusSubscriber(modid = "riftfall")
public final class WorkstationMoves {
    private static String key(BlockPos target) {
        return Long.toString(target.asLong());
    }

    public static void plan(Mob builder, CompoundTag project) {
        var level = (ServerLevel) builder.level();
        for (var entry :
                ArchitectConstruction.blocks(ArchitectProjects.template(builder, project))) {
            if (!level.hasChunkAt(ArchitectProjects.position(project, entry.pos()))) {
                return;
            }
        }
        var moves = project.getCompound("WorkstationMoves");
        var used = new HashSet<BlockPos>();
        var destinations = new HashSet<BlockPos>();
        boolean changed = !project.contains("WorkstationMoves");
        for (var entry :
                ArchitectConstruction.blocks(ArchitectProjects.template(builder, project))) {
            if (net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(entry.state())
                    .isPresent()) {
                destinations.add(ArchitectProjects.position(project, entry.pos()));
            }
        }
        for (String id : moves.getAllKeys()) {
            var existing = moves.getCompound(id);
            if (!existing.getBoolean("Lost")) {
                used.add(BlockPos.of(existing.getLong("Source")));
            }
        }
        var owners = level.getEntitiesOfClass(Villager.class, builder.getBoundingBox().inflate(96));
        if (builder instanceof Villager villager) {
            owners.remove(villager);
            owners.add(0, villager);
        }
        for (var entry :
                ArchitectConstruction.blocks(ArchitectProjects.template(builder, project))) {
            var target = ArchitectProjects.position(project, entry.pos());
            var poi = net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(entry.state());
            var existing = moves.getCompound(key(target));
            if (poi.isEmpty()
                    || (!existing.isEmpty() && !existing.getBoolean("Lost"))
                    || ArchitectProjects.matches(builder, project, entry, target)) {
                continue;
            }
            for (var owner : owners) {
                var job = owner.getBrain().getMemory(MemoryModuleType.JOB_SITE);
                if (owner.getPersistentData().contains("BuilderVillage")
                        && owner.getPersistentData().getLong("BuilderVillage")
                                != builder.getPersistentData().getLong("BuilderVillage")) {
                    continue;
                }
                if (owner.isBaby()
                        || job.isEmpty()
                        || job.get().dimension() != level.dimension()
                        || !owner.getVillagerData().getProfession().heldJobSite().test(poi.get())
                        || owner.getPersistentData().contains("WorkstationTransfer")) {
                    continue;
                }
                var source = job.get().pos();
                if (destinations.contains(source)
                        || used.contains(source)
                        || !level.hasChunkAt(source)
                        || level.getBlockState(source).getBlock() != entry.state().getBlock()) {
                    continue;
                }
                var move = new CompoundTag();
                move.putLong("Source", source.asLong());
                move.putLong("Target", target.asLong());
                move.putUUID("Owner", owner.getUUID());
                move.putString(
                        "Block",
                        BuiltInRegistries.BLOCK.getKey(entry.state().getBlock()).toString());
                moves.put(key(target), move);
                used.add(source);
                changed = true;
                // Existing receipts lose only the unit now supplied by relocation.
                discountOrder(project, entry.state().getBlock().asItem());
                break;
            }
        }
        if (changed) {
            project.put("WorkstationMoves", moves);
            ArchitectProjects.dirty(builder);
        }
    }

    private static void discountOrder(CompoundTag project, Item item) {
        for (var tag : project.getList("Orders", Tag.TAG_COMPOUND)) {
            var order = (CompoundTag) tag;
            if (order.getBoolean("Done")) {
                continue;
            }
            var needs = order.getList("Needs", Tag.TAG_COMPOUND);
            for (int i = 0; i < needs.size(); i++) {
                var need = needs.getCompound(i);
                if (!need.getString("Item")
                        .equals(BuiltInRegistries.ITEM.getKey(item).toString())) {
                    continue;
                }
                int count = need.getInt("Count");
                if (count > 1) {
                    need.putInt("Count", count - 1);
                } else {
                    needs.remove(i);
                }
                if (needs.isEmpty()
                        && order.getInt("Durability") == 0
                        && !order.getBoolean("ReplacementTool")) {
                    order.putBoolean("Done", true);
                }
                return;
            }
        }
    }

    static CompoundTag move(CompoundTag project, BlockPos target) {
        return project.getCompound("WorkstationMoves").getCompound(key(target));
    }

    public static boolean credit(CompoundTag project, BlockPos target) {
        var move = move(project, target);
        return !move.isEmpty() && !move.getBoolean("Lost") && !move.getBoolean("Placed");
    }

    private static CompoundTag transfers(CompoundTag record) {
        if (!record.contains("WorkstationTransfers")) {
            record.put("WorkstationTransfers", new CompoundTag());
        }
        return record.getCompound("WorkstationTransfers");
    }

    private static void status(Mob builder, CompoundTag move, String status) {
        var level = (ServerLevel) builder.level();
        var record = ArchitectProjects.record(builder);
        var state = new CompoundTag();
        state.putString("Status", status);
        state.putLong("Target", move.getLong("Target"));
        transfers(record).put(move.getUUID("Owner").toString(), state);
        if (level.getEntity(move.getUUID("Owner")) instanceof Villager owner) {
            if (status.equals("carried")) {
                var locator = new CompoundTag();
                locator.putString("Dimension", level.dimension().location().toString());
                locator.putLong("Village", builder.getPersistentData().getLong("BuilderVillage"));
                owner.getPersistentData().put("WorkstationTransfer", locator);
            }
            holdProfession(owner);
        }
        ArchitectProjects.dirty(builder);
    }

    /** Called before the native brain can forget a workstation currently being carried. */
    public static boolean holdProfession(Villager owner) {
        var locator = owner.getPersistentData().getCompound("WorkstationTransfer");
        if (locator.isEmpty() || !(owner.level() instanceof ServerLevel current)) {
            return false;
        }
        var dimension =
                net.minecraft.resources.ResourceLocation.tryParse(locator.getString("Dimension"));
        if (dimension == null) {
            return false;
        }
        var level =
                current.getServer()
                        .getLevel(
                                net.minecraft.resources.ResourceKey.create(
                                        net.minecraft.core.registries.Registries.DIMENSION,
                                        dimension));
        if (level == null) {
            return true;
        }
        var record = VillageConstructionData.get(level).village(locator.getLong("Village"));
        var states = transfers(record);
        var state = states.getCompound(owner.getStringUUID());
        if (state.getString("Status").equals("carried")) {
            return true;
        }
        if (state.getString("Status").equals("placed")) {
            var target = BlockPos.of(state.getLong("Target"));
            if (!level.hasChunkAt(target)) {
                return true;
            }
            var poi =
                    net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(
                            level.getBlockState(target));
            if (poi.isPresent()
                    && owner.getVillagerData().getProfession().heldJobSite().test(poi.get())) {
                owner.getBrain()
                        .setMemory(
                                MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), target));
            } else {
                clearJob(owner);
            }
        } else {
            clearJob(owner);
        }
        owner.getPersistentData().remove("WorkstationTransfer");
        states.remove(owner.getStringUUID());
        VillageConstructionData.get(level).setDirty();
        return false;
    }

    private static void clearJob(Villager owner) {
        owner.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
        owner.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
        if (!ArchitectWorkstations.locked(owner)) {
            owner.setVillagerData(owner.getVillagerData().setProfession(VillagerProfession.NONE));
            owner.refreshBrain((ServerLevel) owner.level());
        }
    }

    /** Pick up before construction overwrites a source standing inside the new footprint. */
    static boolean clearSource(Mob builder, CompoundTag project, BlockPos pos) {
        for (String key : project.getCompound("WorkstationMoves").getAllKeys()) {
            var move = project.getCompound("WorkstationMoves").getCompound(key);
            if (!move.getBoolean("Lost")
                    && !move.getBoolean("Placed")
                    && !move.contains("Cargo")
                    && BlockPos.of(move.getLong("Source")).equals(pos)) {
                collect(builder, project, move);
                return true;
            }
        }
        return false;
    }

    /** Return true while the architect is fetching the station, before target placement. */
    static boolean fetch(Mob builder, CompoundTag project, BlockPos target) {
        if (!credit(project, target)) {
            return false;
        }
        var move = move(project, target);
        if (move.contains("Cargo")) {
            builder.setItemSlot(
                    EquipmentSlot.MAINHAND,
                    ItemStack.parseOptional(builder.registryAccess(), move.getCompound("Cargo")));
            builder.setDropChance(EquipmentSlot.MAINHAND, 0);
            return false;
        }
        collect(builder, project, move);
        return true;
    }

    static void collect(Mob builder, CompoundTag project, CompoundTag move) {
        var level = (ServerLevel) builder.level();
        var source = BlockPos.of(move.getLong("Source"));
        if (!level.hasChunkAt(source)) {
            return;
        }
        var block = level.getBlockState(source);
        if (!BuiltInRegistries.BLOCK
                .getKey(block.getBlock())
                .toString()
                .equals(move.getString("Block"))) {
            lost(builder, project, move);
            return;
        }
        if (builder.distanceToSqr(source.getX() + .5, source.getY(), source.getZ() + .5) > 16) {
            builder.getNavigation()
                    .moveTo(source.getX() + .5, source.getY(), source.getZ() + .5, 1);
            return;
        }
        var stack = new ItemStack(block.getBlock().asItem());
        var stateData = net.minecraft.world.item.component.BlockItemStateProperties.EMPTY;
        var placementProperties =
                Set.of(
                        "facing",
                        "horizontal_facing",
                        "axis",
                        "rotation",
                        "face",
                        "waterlogged",
                        "open",
                        "powered");
        for (var property : block.getProperties()) {
            if (!placementProperties.contains(property.getName())) {
                stateData = stateData.with(property, block);
            }
        }
        if (!stateData.isEmpty()) {
            stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, stateData);
        }
        var entity = level.getBlockEntity(source);
        if (entity != null) {
            move.put("BlockEntity", entity.saveWithFullMetadata(level.registryAccess()));
            entity.saveToItem(stack, level.registryAccess());
        }
        move.put("Cargo", stack.save(level.registryAccess()));
        move.putUUID("Carrier", builder.getUUID());
        status(builder, move, "carried");
        var poi = level.getPoiManager();
        if (poi.getType(source).isPresent()) {
            poi.release(source);
        }
        // Removing the container first prevents its onRemove hook from spilling duplicate contents.
        level.removeBlockEntity(source);
        level.setBlock(source, Blocks.AIR.defaultBlockState(), 3);
        builder.setItemSlot(EquipmentSlot.MAINHAND, stack.copy());
        builder.setDropChance(EquipmentSlot.MAINHAND, 0);
        builder.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        ArchitectProjects.dirty(builder);
    }

    static boolean finish(Mob builder, CompoundTag project, BlockPos target) {
        var move = move(project, target);
        if (!move.contains("Cargo") || move.getBoolean("Lost") || move.getBoolean("Placed")) {
            return false;
        }
        var level = (ServerLevel) builder.level();
        var stack = ItemStack.parseOptional(level.registryAccess(), move.getCompound("Cargo"));
        var restoredState =
                stack.getOrDefault(
                                net.minecraft.core.component.DataComponents.BLOCK_STATE,
                                net.minecraft.world.item.component.BlockItemStateProperties.EMPTY)
                        .apply(level.getBlockState(target));
        level.setBlock(target, restoredState, 2);
        var entity = level.getBlockEntity(target);
        if (entity != null) {
            if (move.contains("BlockEntity")) {
                entity.loadWithComponents(move.getCompound("BlockEntity"), level.registryAccess());
            }
            entity.applyComponentsFromItemStack(stack);
            entity.setChanged();
        }
        var type =
                net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(
                        level.getBlockState(target));
        if (type.isPresent()) {
            var manager = level.getPoiManager();
            if (manager.getType(target).filter(type.get()::equals).isEmpty()) {
                manager.remove(target);
                manager.add(target, type.get());
            }
            manager.take(h -> h.equals(type.get()), (h, p) -> p.equals(target), target, 0);
        }
        move.remove("Cargo");
        move.remove("Carrier");
        move.remove("BlockEntity");
        move.putBoolean("Placed", true);
        status(builder, move, "placed");
        builder.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ArchitectProjects.dirty(builder);
        return true;
    }

    private static void lost(Mob builder, CompoundTag project, CompoundTag move) {
        if (move.getBoolean("Lost") || move.getBoolean("Placed")) {
            return;
        }
        move.putBoolean("Lost", true);
        move.remove("Cargo");
        move.remove("Carrier");
        move.remove("BlockEntity");
        status(builder, move, "lost");
        var item =
                BuiltInRegistries.BLOCK
                        .get(
                                net.minecraft.resources.ResourceLocation.parse(
                                        move.getString("Block")))
                        .asItem();
        var orders = project.getList("Orders", Tag.TAG_COMPOUND);
        if (project.contains("Orders")) {
            MaterialOrders.add(orders, Map.of(item, 1), 1, MaterialOrders.category(item));
        }
        ArchitectProjects.dirty(builder);
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob builder)
                || builder.level().isClientSide
                || !builder.getPersistentData().contains("BuilderVillage")) {
            return;
        }
        var record = ArchitectProjects.record(builder);
        var project = record.getCompound("Project");
        for (String key : project.getCompound("WorkstationMoves").getAllKeys()) {
            var move = project.getCompound("WorkstationMoves").getCompound(key);
            if (!move.contains("Cargo")
                    || !move.hasUUID("Carrier")
                    || !move.getUUID("Carrier").equals(builder.getUUID())
                    || move.getBoolean("Lost")
                    || move.getBoolean("Placed")) {
                continue;
            }
            var stack =
                    ItemStack.parseOptional(builder.registryAccess(), move.getCompound("Cargo"));
            if (!stack.isEmpty()) {
                var drop =
                        new ItemEntity(
                                builder.level(),
                                builder.getX(),
                                builder.getY(),
                                builder.getZ(),
                                stack);
                drop.setDefaultPickUpDelay();
                event.getDrops().add(drop);
            }
            lost(builder, project, move);
        }
        builder.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    private WorkstationMoves() {}
}
