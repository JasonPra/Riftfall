package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.compat.settlement.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.mixin.VillageTemplateAccess;

import java.util.*;

/** Architects place one paid-for block at a time. No material means no construction progress. */
public final class ArchitectConstruction {
    private static final Map<StructureTemplate, List<StructureTemplate.StructureBlockInfo>>
            BLUEPRINTS = Collections.synchronizedMap(new WeakHashMap<>());

    private static StructureStart village(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
    }

    public static void bootstrap(VillageResident resident) {
        if (resident.level().isClientSide
                || resident.tickCount < 600
                || resident.tickCount % 1200 != 0
                || resident.isBaby()) {
            return;
        }
        var level = (ServerLevel) resident.level();
        var village = village(level, resident.blockPosition());
        if (!village.isValid()) {
            return;
        }
        var data = VillageConstructionData.get(level);
        var record = data.village(village.getChunkPos().toLong());
        if (record.contains("Hut")) {
            return;
        }
        var builders =
                level.getEntitiesOfClass(
                        AssociationNpc.class,
                        net.minecraft.world.phys.AABB.of(village.getBoundingBox()).inflate(64),
                        n -> n.role() == AssociationNpc.Role.ARCHITECT);
        if (!builders.isEmpty()) {
            record.putLong("Hut", builders.getFirst().blockPosition().asLong());
            data.setDirty();
            return;
        }
        var template =
                level.getStructureManager()
                        .getOrCreate(
                                CivicPlots.Kind.BUILDER.id(style(level, resident.blockPosition())));
        var site = RuntimePlots.find(level, village, template);
        if (site == null) {
            return;
        }
        if (template.placeInWorld(
                level,
                site.origin(),
                site.origin(),
                new StructurePlaceSettings().setRotation(site.rotation()).setIgnoreEntities(false),
                level.random,
                2)) {
            record.putLong("Hut", site.origin().asLong());
            for (var builder :
                    level.getEntitiesOfClass(
                            AssociationNpc.class,
                            new net.minecraft.world.phys.AABB(site.origin()).inflate(24),
                            n -> n.role() == AssociationNpc.Role.ARCHITECT)) {
                builder.getPersistentData()
                        .putLong("BuilderVillage", village.getChunkPos().toLong());
            }
            data.setDirty();
        }
    }

    public static String style(ServerLevel level, BlockPos p) {
        var biome = level.getBiome(p);
        if (biome.is(net.minecraft.world.level.biome.Biomes.DESERT)) {
            return "desert";
        }
        if (biome.is(net.minecraft.tags.BiomeTags.IS_SAVANNA)) {
            return "savanna";
        }
        if (biome.value().getBaseTemperature() <= .15) {
            return "snowy";
        }
        if (biome.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) {
            return "taiga";
        }
        return "plains";
    }

    public static void tick(AssociationNpc architect) {
        if (architect.level().isClientSide
                || architect.role() != AssociationNpc.Role.ARCHITECT
                || architect.tickCount % 200 != 0) {
            return;
        }
        var level = (ServerLevel) architect.level();
        var start =
                village(
                        level,
                        architect.home() == null ? architect.blockPosition() : architect.home());
        if (!start.isValid() && architect.getPersistentData().contains("BuilderVillage")) {
            long key = architect.getPersistentData().getLong("BuilderVillage");
            var registry =
                    level.registryAccess()
                            .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            start =
                    level
                            .structureManager()
                            .startsForStructure(
                                    new net.minecraft.world.level.ChunkPos(key),
                                    s -> {
                                        var id = registry.getKey(s);
                                        return id != null
                                                && id.getNamespace().equals("minecraft")
                                                && id.getPath().startsWith("village_");
                                    })
                            .stream()
                            .filter(s -> s.getChunkPos().toLong() == key)
                            .findFirst()
                            .orElse(StructureStart.INVALID_START);
        }
        if (!start.isValid()) {
            return;
        }
        long key = start.getChunkPos().toLong();
        architect.getPersistentData().putLong("BuilderVillage", key);
        var data = VillageConstructionData.get(level);
        var record = data.village(key);
        record.putLong("Hut", architect.home().asLong());
        record.putUUID("Architect", architect.getUUID());
        data.setDirty();
        var chest = stock(architect);
        if (chest == null) {
            return;
        }
        if (record.contains("Project")) {
            return;
        }
        for (var kind : new CivicPlots.Kind[] {CivicPlots.Kind.ASSOCIATION, CivicPlots.Kind.JAIL}) {
            if (record.getBoolean("Completed_" + kind.path) || has(start, kind)) {
                continue;
            }
            if (kind == CivicPlots.Kind.JAIL
                    && org.Azkerash.riftfall.justice.JailService.nearby(
                                    level, architect.blockPosition())
                            != null) {
                continue;
            }
            var template =
                    level.getStructureManager()
                            .getOrCreate(kind.id(style(level, architect.blockPosition())));
            var site = RuntimePlots.find(level, start, template);
            if (site == null) {
                return;
            }
            var project = new CompoundTag();
            project.putString(
                    "Template", kind.id(style(level, architect.blockPosition())).toString());
            project.putString("Kind", kind.path);
            project.putLong("Origin", site.origin().asLong());
            project.putString("Rotation", site.rotation().name());
            project.putInt("Cursor", 0);
            record.put("Project", project);
            data.setDirty();
            return;
        }
    }

    private static boolean has(StructureStart start, CivicPlots.Kind kind) {
        return start.getPieces().stream()
                .filter(PoolElementStructurePiece.class::isInstance)
                .map(PoolElementStructurePiece.class::cast)
                .anyMatch(
                        p ->
                                p.getElement()
                                                instanceof
                                                net.minecraft.world.level.levelgen.structure.pools
                                                                        .SinglePoolElement
                                                                single
                                        && ((org.Azkerash.riftfall.mixin.VillagePoolElementAccess)
                                                        single)
                                                .riftfall$template()
                                                .left()
                                                .filter(
                                                        id ->
                                                                id.getNamespace().equals("riftfall")
                                                                        && id.getPath()
                                                                                .endsWith(
                                                                                        "/"
                                                                                                + kind.path))
                                                .isPresent());
    }

    public static StockChest stock(AssociationNpc npc) {
        var level = (ServerLevel) npc.level();
        var tag = npc.getPersistentData();
        if (tag.contains("BuilderChest")) {
            var pos = BlockPos.of(tag.getLong("BuilderChest"));
            if (level.hasChunkAt(pos)
                    && level.getBlockEntity(pos) instanceof StockChest chest
                    && npc.getUUID().equals(chest.owner())) {
                return chest;
            }
            return null;
        }
        for (var p :
                BlockPos.betweenClosed(
                        npc.blockPosition().offset(-8, -2, -8),
                        npc.blockPosition().offset(8, 4, 8))) {
            if (level.hasChunkAt(p)
                    && level.getBlockEntity(p) instanceof StockChest chest
                    && chest.owner() == null) {
                chest.claim(npc.getUUID());
                tag.putLong("BuilderChest", p.asLong());
                if (!chest.getPersistentData().getBoolean("BuilderSupplied")) {
                    var supplies = TradeInventory.copy(chest, chest.getContainerSize());
                    for (var stack :
                            List.of(
                                    new ItemStack(Items.IRON_PICKAXE),
                                    new ItemStack(Items.IRON_AXE),
                                    new ItemStack(Items.IRON_SHOVEL),
                                    new ItemStack(Items.COBBLESTONE, 64),
                                    new ItemStack(Items.SPRUCE_PLANKS, 64),
                                    new ItemStack(Items.SPRUCE_LOG, 32),
                                    new ItemStack(Items.STONE_BRICKS, 64))) {
                        TradeInventory.add(supplies, stack);
                    }
                    TradeInventory.commit(chest, supplies);
                    chest.getPersistentData().putBoolean("BuilderSupplied", true);
                    chest.setChanged();
                }
                return chest;
            }
        }
        return null;
    }

    private static CompoundTag record(AssociationNpc npc) {
        return VillageConstructionData.get((ServerLevel) npc.level())
                .village(npc.getPersistentData().getLong("BuilderVillage"));
    }

    private static List<StructureTemplate.StructureBlockInfo> blocks(StructureTemplate template) {
        return BLUEPRINTS.computeIfAbsent(
                template,
                t -> {
                    var palettes = ((VillageTemplateAccess) t).riftfall$palettes();
                    if (palettes.isEmpty()) {
                        return List.of();
                    }
                    return palettes.getFirst().blocks().stream()
                            .filter(b -> !b.state().isAir())
                            .sorted(
                                    Comparator.comparingInt(
                                                    (StructureTemplate.StructureBlockInfo b) ->
                                                            b.state()
                                                                            .is(
                                                                                    org.Azkerash
                                                                                            .riftfall
                                                                                            .justice
                                                                                            .JusticeContent
                                                                                            .VAULT
                                                                                            .get())
                                                                    ? 1
                                                                    : 0)
                                            .thenComparingInt(b -> b.pos().getY())
                                            .thenComparingInt(b -> b.pos().getZ())
                                            .thenComparingInt(b -> b.pos().getX()))
                            .toList();
                });
    }

    private static ItemStack material(BlockState state) {
        if (state.is(Blocks.JIGSAW)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.FARMLAND)) {
            return new ItemStack(Items.DIRT);
        }
        if (state.is(org.Azkerash.riftfall.justice.JusticeContent.BUNK.get())
                && state.getValue(BedBlock.PART) == BedPart.FOOT) {
            return new ItemStack(Items.GRAY_BED);
        }
        if (state.is(org.Azkerash.riftfall.justice.JusticeContent.VAULT.get())) {
            return new ItemStack(Items.CHEST);
        }
        if (state.getBlock() instanceof WallSignBlock) {
            return new ItemStack(Items.SPRUCE_SIGN);
        }
        if (state.hasProperty(DoorBlock.HALF)
                && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            return ItemStack.EMPTY;
        }
        if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(state.getBlock().asItem());
    }

    private static int slot(StockChest chest, ItemStack needed) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).is(needed.getItem())) {
                return i;
            }
        }
        return -1;
    }

    public static Component status(AssociationNpc npc) {
        if (!npc.getPersistentData().contains("BuilderVillage")) {
            return Component.translatable("message.riftfall.architect_surveying");
        }
        var record = record(npc);
        if (!record.contains("Project")) {
            return Component.translatable("message.riftfall.architect_idle");
        }
        var project = record.getCompound("Project");
        return Component.translatable(
                "message.riftfall.architect_progress",
                project.getString("Kind").replace('_', ' '),
                project.getInt("Cursor"),
                project.getString("Missing"));
    }

    public static final class WorkGoal extends Goal {
        private final AssociationNpc npc;

        public WorkGoal(AssociationNpc npc) {
            this.npc = npc;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return npc.role() == AssociationNpc.Role.ARCHITECT
                    && npc.getPersistentData().contains("BuilderVillage")
                    && record(npc).contains("Project");
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            if (npc.tickCount % 10 != 0 || npc.hurtTime > 0) {
                return;
            }
            work(npc);
        }

        @Override
        public void stop() {
            npc.getNavigation().stop();
        }
    }

    private static void work(AssociationNpc npc) {
        var level = (ServerLevel) npc.level();
        var chest = stock(npc);
        if (chest == null) {
            return;
        }
        var data = VillageConstructionData.get(level);
        var record = record(npc);
        var project = record.getCompound("Project");
        var template =
                level.getStructureManager()
                        .getOrCreate(
                                net.minecraft.resources.ResourceLocation.parse(
                                        project.getString("Template")));
        var blocks = blocks(template);
        int cursor = project.getInt("Cursor");
        var rotation = Rotation.valueOf(project.getString("Rotation"));
        var origin = BlockPos.of(project.getLong("Origin"));
        if (cursor >= blocks.size()) {
            finish(level, template, origin, rotation, project.getString("Kind"));
            record.putBoolean("Completed_" + project.getString("Kind"), true);
            record.remove("Project");
            data.setDirty();
            return;
        }
        var entry = blocks.get(cursor);
        var pos =
                StructureTemplate.transform(entry.pos(), Mirror.NONE, rotation, BlockPos.ZERO)
                        .offset(origin);
        var target = entry.state().rotate(rotation);
        if (target.is(Blocks.JIGSAW)) {
            target = Blocks.DIRT_PATH.defaultBlockState();
        }
        if (!level.hasChunkAt(pos)) {
            return;
        }
        if (level.getBlockState(pos).equals(target)) {
            project.putInt("Cursor", cursor + 1);
            data.setDirty();
            return;
        }
        boolean foundation = entry.pos().getY() == 0;
        if (foundation && level.getBlockState(pos.below()).isAir()) {
            var below = pos.below();
            int depth = 0;
            while (level.getBlockState(below.below()).isAir() && depth++ < 8) {
                below = below.below();
            }
            if (depth >= 8) {
                project.putString("Missing", "a supported foundation");
                return;
            }
            pos = below;
            target = Blocks.COBBLESTONE.defaultBlockState();
        }
        if (!org.Azkerash.riftfall.compat.worldgen.VillageRoads.natural(level.getBlockState(pos))) {
            project.putString("Missing", "a clear construction site");
            return;
        }
        var needed = material(target);
        int materialSlot = needed.isEmpty() ? -1 : slot(chest, needed);
        if (!needed.isEmpty() && materialSlot < 0) {
            project.putString("Missing", needed.getHoverName().getString());
            data.setDirty();
            return;
        }
        int tool = -1;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).getItem() instanceof DiggerItem) {
                tool = i;
                break;
            }
        }
        if (tool < 0) {
            project.putString("Missing", "a building tool");
            data.setDirty();
            return;
        }
        if (npc.distanceToSqr(pos.getX() + .5, npc.getY(), pos.getZ() + .5) > 36) {
            npc.getNavigation().moveTo(pos.getX() + .5, origin.getY() + 1, pos.getZ() + .5, 1);
            return;
        }
        npc.getLookControl().setLookAt(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
        // Consume only after every placement precondition is known. Drops are not generated by
        // grading natural earth.
        if (materialSlot >= 0) {
            chest.getItem(materialSlot).shrink(1);
        }
        var toolStack = chest.getItem(tool);
        npc.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, toolStack.copy());
        if (toolStack.isDamageableItem()) {
            toolStack.setDamageValue(toolStack.getDamageValue() + 1);
            if (toolStack.getDamageValue() >= toolStack.getMaxDamage()) {
                toolStack.shrink(1);
            }
        }
        level.setBlock(pos, target, 2);
        if (entry.nbt() != null && level.getBlockEntity(pos) != null) {
            level.getBlockEntity(pos).loadWithComponents(entry.nbt(), level.registryAccess());
        }
        chest.setChanged();
        npc.swing(InteractionHand.MAIN_HAND);
        project.putString("Missing", "");
        if (!foundation
                || pos.equals(
                        StructureTemplate.transform(
                                        entry.pos(), Mirror.NONE, rotation, BlockPos.ZERO)
                                .offset(origin))) {
            project.putInt("Cursor", cursor + 1);
        }
        data.setDirty();
    }

    private static void finish(
            ServerLevel level,
            StructureTemplate template,
            BlockPos origin,
            Rotation rotation,
            String kind) {
        BlockPos base =
                kind.equals("association") ? new BlockPos(12, 1, 12) : new BlockPos(10, 1, 12);
        var roles =
                kind.equals("association")
                        ? List.of(
                                AssociationNpc.Role.RECEPTIONIST,
                                AssociationNpc.Role.QUARTERMASTER,
                                AssociationNpc.Role.APPRAISER,
                                AssociationNpc.Role.GUARD)
                        : List.of(AssociationNpc.Role.GUARD, AssociationNpc.Role.GUARD);
        int i = 0;
        for (var role : roles) {
            BlockPos local;
            if (kind.equals("association")) {
                local =
                        switch (role) {
                            case RECEPTIONIST -> base.offset(0, 0, -1);
                            case QUARTERMASTER -> base.offset(5, 0, 0);
                            case APPRAISER -> base.offset(-4, 0, -6);
                            default -> base.offset(0, 0, 5);
                        };
            } else {
                local = base.offset(i == 0 ? -4 : 4, 0, 5);
            }
            var p =
                    StructureTemplate.transform(local, Mirror.NONE, rotation, BlockPos.ZERO)
                            .offset(origin);
            var npc = AssociationEntities.STAFF.get().create(level);
            if (npc != null) {
                npc.moveTo(p.getX() + .5, p.getY() + .0625, p.getZ() + .5, 0, 0);
                npc.setRole(role);
                npc.setHome(p);
                level.addFreshEntity(npc);
            }
            i++;
        }
    }

    private ArchitectConstruction() {}
}
