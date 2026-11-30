package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Permanent removal is a phase of the existing shared construction job, not a second scheduler. */
public final class Demolition {
    public static final String KEY = "Demolition";

    public static boolean active(CompoundTag p) {
        return p.contains(KEY);
    }

    public static boolean teardown(CompoundTag p) {
        return active(p) && !p.getCompound(KEY).getBoolean("Ground");
    }

    public static BoundingBox bounds(CompoundTag p) {
        return RelocationJobs.box(p.getCompound(KEY), "Bounds");
    }

    public static boolean tool(Mob npc) {
        return !new DemolitionCargo(npc).getItem(0).isEmpty();
    }

    public static boolean pending(ServerLevel level, long village, BlockPos pos) {
        return ConstructionSites.records(VillageConstructionData.get(level).village(village))
                .stream()
                .anyMatch(
                        r ->
                                active(r.getCompound("Project"))
                                        && bounds(r.getCompound("Project")).isInside(pos));
    }

    public static boolean request(Mob architect, String building) {
        if (!(architect.level() instanceof ServerLevel level)
                || !ArchitectConstruction.isArchitect(architect)
                || !ConstructionSites.hasWorkshop(architect)) return false;
        var root = ConstructionSites.root(architect);
        var original = root.getCompound("Buildings").getCompound(building);
        if (original.isEmpty()
                || original.getIntArray("Bounds").length != 6
                || original.getString("Kind").equals("jailhouse")) return false;
        for (String owner : root.getCompound("WorkshopOwners").getAllKeys())
            if (root.getCompound("WorkshopOwners").getString(owner).equals(building)) return false;
        var box = RelocationJobs.box(original, "Bounds");
        if ((long) box.getXSpan() * box.getYSpan() * box.getZSpan() > 65536
                || ConstructionSites.reserved(level, root, box)) return false;
        var cells = new LinkedHashMap<BlockPos, BlockState>();
        for (var pos : RelocationJobs.positions(box)) {
            if (!level.hasChunkAt(pos)
                    || !supported(level, pos)
                    || MeteorRecovery.blocksRepair(
                            level, architect.getPersistentData().getLong("BuilderVillage"), pos)
                    || VillageProperty.playerLand(level, pos)
                    || level.getBlockState(pos).getDestroySpeed(level, pos) < 0
                    || !level.getFluidState(pos).isEmpty()
                    || level.getBlockState(pos)
                            .is(org.Azkerash.riftfall.justice.JusticeContent.VAULT.get()))
                return false;
            if (!level.getBlockState(pos).isAir())
                cells.put(pos.immutable(), Blocks.AIR.defaultBlockState());
        }
        if (cells.isEmpty()) return false;
        var p =
                ArchitectProjects.descriptor(
                        ResourceLocation.parse("riftfall:demolition"),
                        "village_repairs",
                        new BlockPos(box.minX(), box.minY(), box.minZ()),
                        Rotation.NONE);
        RelocationJobs.writeInline(p, cells, new BlockPos(box.minX(), box.minY(), box.minZ()));
        var state = new CompoundTag();
        state.put("Original", original.copy());
        state.putIntArray("Bounds", original.getIntArray("Bounds"));
        p.put(KEY, state);
        if (ArchitectProjects.supplies(architect)
                instanceof net.minecraft.world.level.block.entity.BlockEntity chest)
            p.putLong("MaterialStore", chest.getBlockPos().asLong());
        p.putString("BuildingKey", building);
        p.putBoolean("Approved", true);
        p.putBoolean("Renovation", true);
        ConstructionSites.enqueue(
                level,
                architect.getPersistentData().getLong("BuilderVillage"),
                p,
                ConstructionJobQueue.REPAIR,
                null);
        return true;
    }

    private static boolean supported(ServerLevel level, BlockPos pos) {
        var be = level.getBlockEntity(pos);
        return be == null
                || be instanceof Container
                || be instanceof net.minecraft.world.level.block.entity.SignBlockEntity
                || be instanceof net.minecraft.world.level.block.entity.BannerBlockEntity
                || be instanceof net.minecraft.world.level.block.entity.SkullBlockEntity
                || be instanceof net.minecraft.world.level.block.entity.BellBlockEntity;
    }

    private static int toolSlot(Container chest) {
        for (int i = 0; i < chest.getContainerSize(); i++)
            if (ConstructionMaterials.durability(chest.getItem(i)) > 0) return i;
        return -1;
    }

    private static int chargeSlot(Container chest) {
        for (int i = 0; i < chest.getContainerSize(); i++)
            if (chest.getItem(i).is(ConstructionContent.DEMOLITION_TNT.get().asItem())) return i;
        return -1;
    }

    private static void missing(Mob npc, CompoundTag p, String text) {
        p.putString("Missing", text);
        ArchitectProjects.dirty(npc);
    }

    private static boolean accessStock(Mob npc, Container chest) {
        return chest instanceof net.minecraft.world.level.block.entity.BlockEntity be
                && ConstructionAccess.approach(npc, be.getBlockPos());
    }

    private static boolean deposit(Mob npc, Container chest, DemolitionCargo cargo, boolean tool) {
        if (!accessStock(npc, chest)) return false;
        var pack = InventoryTransactions.copy(chest, chest.getContainerSize());
        for (int i = tool ? 0 : 1; i < 9; i++)
            if (!InventoryTransactions.add(pack, cargo.getItem(i))) return false;
        InventoryTransactions.commit(chest, pack);
        for (int i = tool ? 0 : 1; i < 9; i++) cargo.setItem(i, ItemStack.EMPTY);
        return true;
    }

    static boolean finishCargo(Mob npc, CompoundTag p, Container stock) {
        if (!active(p)) return true;
        var pack = new DemolitionCargo(npc);
        if (!pack.isEmpty() && !deposit(npc, stock, pack, true)) {
            missing(npc, p, "space and access to the supply room");
            return false;
        }
        var other = ArchitectTeam.other(npc);
        return other == null || new DemolitionCargo(other).isEmpty();
    }

    private static int load(DemolitionCargo c) {
        int n = 0;
        for (int i = 1; i < 9; i++) n += c.getItem(i).getCount();
        return n;
    }

    static boolean work(Mob npc, CompoundTag p, Container stock, BlockPos pos, int index) {
        if (active(p) && VillageProperty.playerLand((ServerLevel) npc.level(), pos)) {
            missing(npc, p, "the parcel is now player-owned");
            return true;
        }
        if (!teardown(p)) return false;
        if (!VillagePlanner.canProceed(npc, p)) {
            missing(
                    npc,
                    p,
                    "the replacement must remain complete and the condemned site must be unused");
            return true;
        }
        var level = (ServerLevel) npc.level();
        var cargo = new DemolitionCargo(npc);
        if (load(cargo) >= 32) {
            if (!deposit(npc, stock, cargo, false))
                missing(npc, p, "space and access to the supply room");
            return true;
        }
        if (cargo.getItem(0).isEmpty() || ConstructionMaterials.durability(cargo.getItem(0)) == 0) {
            if (!cargo.getItem(0).isEmpty() && !deposit(npc, stock, cargo, true)) return true;
            int slot = toolSlot(stock);
            if (slot < 0) {
                missing(npc, p, "a building tool");
                return true;
            }
            if (!accessStock(npc, stock)) return true;
            cargo.setItem(0, stock.removeItem(slot, 1));
            return true;
        }
        if (!ArchitectScaffolding.build(npc, p, stock, pos.getY())) return true;
        if (BuildClearance.occupied(npc, pos) || !ConstructionAccess.removal(npc, pos)) return true;
        if (chargeSlot(stock) >= 0 || p.getCompound(KEY).contains("Fuse")) {
            if (blast(npc, p, stock, pos, cargo.getItem(0))) return true;
        }
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            WorkProgress.placed(npc, p, index);
            return true;
        }
        if (state.getDestroySpeed(level, pos) < 0
                || !supported(level, pos)
                || !level.getFluidState(pos).isEmpty()
                || VillageProperty.playerLand(level, pos)) {
            missing(npc, p, "clear the changed demolition site");
            return true;
        }
        if (state.requiresCorrectToolForDrops() && !cargo.getItem(0).isCorrectToolForDrops(state)) {
            missing(npc, p, "a tool suitable for this block");
            return true;
        }
        if (level.getBlockEntity(pos) instanceof Container contents && !contents.isEmpty()) {
            for (int i = 0; i < contents.getContainerSize(); i++)
                if (!contents.getItem(i).isEmpty()) {
                    var copy = InventoryTransactions.copy(cargo, 9);
                    if (!InventoryTransactions.add(copy, contents.getItem(i), 1)) {
                        deposit(npc, stock, cargo, false);
                        return true;
                    }
                    InventoryTransactions.commit(cargo, copy);
                    contents.setItem(i, ItemStack.EMPTY);
                    contents.setChanged();
                    return true;
                }
        }
        var copy = InventoryTransactions.copy(cargo, 9);
        for (var drop :
                Block.getDrops(state, level, pos, level.getBlockEntity(pos), npc, cargo.getItem(0)))
            if (!InventoryTransactions.add(copy, drop, 1)) {
                deposit(npc, stock, cargo, false);
                return true;
            }
        var tool = copy.get(0);
        if (tool.isDamageableItem()) {
            tool.setDamageValue(tool.getDamageValue() + 1);
            if (tool.getDamageValue() >= tool.getMaxDamage()) copy.set(0, ItemStack.EMPTY);
        }
        if (!level.removeBlock(pos, false)) return true;
        InventoryTransactions.commit(cargo, copy);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        NpcAccounts.worked(npc);
        WorkProgress.placed(npc, p, index);
        p.putString("Missing", "");
        return true;
    }

    /**
     * Finite, bounded salvage explosion: capacity and every block are validated before consumption.
     */
    private static boolean blast(
            Mob npc, CompoundTag p, Container stock, BlockPos center, ItemStack tool) {
        var level = (ServerLevel) npc.level();
        var d = p.getCompound(KEY);
        long now = level.getGameTime();
        if (!d.contains("Fuse")) {
            d.putLong("Fuse", now + 40);
            d.putUUID("FuseOwner", npc.getUUID());
            d.putLong("Blast", center.asLong());
            ArchitectProjects.dirty(npc);
            return true;
        }
        if (d.hasUUID("FuseOwner") && !d.getUUID("FuseOwner").equals(npc.getUUID())) {
            var owner = level.getEntity(d.getUUID("FuseOwner"));
            if (owner instanceof Mob worker
                    && worker.isAlive()
                    && ConstructionJobQueue.assigned(
                                    ConstructionSites.board(ConstructionSites.root(npc)),
                                    worker.getUUID())
                            .equals(p.getString("Id"))) return true;
            d.remove("Fuse");
            d.remove("FuseOwner");
            return true;
        }
        center = BlockPos.of(d.getLong("Blast"));
        level.sendParticles(
                net.minecraft.core.particles.ParticleTypes.SMOKE,
                center.getX() + .5,
                center.getY() + .7,
                center.getZ() + .5,
                2,
                .1,
                .1,
                .1,
                .01);
        if (now < d.getLong("Fuse")) return true;
        int charge = chargeSlot(stock);
        if (charge < 0) {
            d.remove("Fuse");
            return false;
        }
        var box = bounds(p);
        var cells = new ArrayList<BlockPos>();
        boolean team = ArchitectTeam.other(npc) != null;
        int side = ArchitectTeam.leader(npc) ? 0 : 1;
        for (var pos : RelocationJobs.positions(box)) {
            if (pos.getY() > center.getY()
                    || pos.getY() < center.getY() - 2
                    || pos.distSqr(center) > 9
                    || team && ((pos.getX() * 2 <= box.minX() + box.maxX() ? 0 : 1) != side)
                    || level.getBlockState(pos).isAir()) continue;
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(.05))
                    .isEmpty()) {
                d.remove("Fuse");
                d.remove("FuseOwner");
                return false;
            }
            if (!level.hasChunkAt(pos)
                    || !supported(level, pos)
                    || !level.getFluidState(pos).isEmpty()
                    || VillageProperty.playerLand(level, pos)
                    || level.getBlockState(pos).getDestroySpeed(level, pos) < 0) {
                missing(npc, p, "a clear, unoccupied demolition area");
                return true;
            }
            cells.add(pos.immutable());
        }
        cells.sort(
                Comparator.<BlockPos>comparingInt(BlockPos::getY)
                        .reversed()
                        .thenComparingDouble(p0 -> p0.distSqr(BlockPos.of(d.getLong("Blast")))));
        if (cells.size() > 32) cells.subList(32, cells.size()).clear();
        if (cells.isEmpty()) {
            d.remove("Fuse");
            return false;
        }
        var pack = InventoryTransactions.copy(stock, stock.getContainerSize());
        pack.get(charge).shrink(1);
        for (var pos : cells) {
            var be = level.getBlockEntity(pos);
            var drops = Block.getDrops(level.getBlockState(pos), level, pos, be, npc, tool);
            boolean embedded = drops.stream().anyMatch(s -> s.has(DataComponents.CONTAINER));
            if (be instanceof Container c && !embedded)
                for (int i = 0; i < c.getContainerSize(); i++)
                    if (!InventoryTransactions.add(pack, c.getItem(i))) {
                        missing(npc, p, "space in the supply room for demolition salvage");
                        return true;
                    }
            for (var item : drops)
                if (!InventoryTransactions.add(pack, item)) {
                    missing(npc, p, "space in the supply room for demolition salvage");
                    return true;
                }
        }
        for (var pos : cells) {
            if (level.getBlockEntity(pos) instanceof Container c) c.clearContent();
            level.removeBlock(pos, false);
        }
        InventoryTransactions.commit(stock, pack);
        d.remove("Fuse");
        d.putInt("ChargesUsed", d.getInt("ChargesUsed") + 1);
        var work = p.getCompound("CrewWork");
        work.putInt(npc.getStringUUID(), work.getInt(npc.getStringUUID()) + cells.size());
        p.put("CrewWork", work);
        NpcAccounts.worked(npc);
        level.sendParticles(
                net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                center.getX() + .5,
                center.getY() + .5,
                center.getZ() + .5,
                4,
                .5,
                .5,
                .5,
                .01);
        level.playSound(
                null,
                center,
                net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),
                net.minecraft.sounds.SoundSource.BLOCKS,
                .7f,
                1.2f);
        p.putString("Missing", "");
        ArchitectProjects.dirty(npc);
        return true;
    }

    static boolean completed(Mob npc, CompoundTag p) {
        if (!active(p)) return false;
        var d = p.getCompound(KEY);
        var box = bounds(p);
        var level = (ServerLevel) npc.level();
        var root = ConstructionSites.root(npc);
        if (teardown(p)) {
            d.putBoolean("Ground", true);
            var floor = new ArrayList<BlockPos>();
            for (int x = box.minX(); x <= box.maxX(); x++)
                for (int z = box.minZ(); z <= box.maxZ(); z++)
                    floor.add(new BlockPos(x, box.minY(), z));
            RelocationJobs.inline(
                    p,
                    floor,
                    Blocks.GRASS_BLOCK.defaultBlockState(),
                    new BlockPos(box.minX(), box.minY(), box.minZ()));
            p.putBoolean("Renovation", true);
            p.remove("Orders");
            p.putBoolean("Approved", true);
            ArchitectProjects.dirty(npc);
            return true;
        }
        root.getCompound("Buildings").remove(p.getString("BuildingKey"));
        root.getCompound("WorkplaceRequests").remove(d.getCompound("Original").getString("Kind"));
        ConstructionSites.shared(root, "RetiredPlots")
                .putBoolean(Arrays.toString(d.getIntArray("Bounds")), true);
        for (var pos : RelocationJobs.positions(box)) VillageSurface.adopt(level, pos);
        for (var v : level.getEntitiesOfClass(Villager.class, AABB.of(box).inflate(96)))
            for (var memory :
                    List.of(
                            MemoryModuleType.JOB_SITE,
                            MemoryModuleType.HOME,
                            MemoryModuleType.MEETING_POINT)) {
                var site = v.getBrain().getMemory(memory);
                if (site.isPresent()
                        && site.get().dimension() == level.dimension()
                        && box.isInside(site.get().pos())) {
                    v.releasePoi(memory);
                    v.getBrain().eraseMemory(memory);
                }
            }
        ArchitectTeam.completed(npc, p);
        var record = ArchitectProjects.record(npc);
        ConstructionSites.remember(npc, record, p);
        if (record.contains("Quest")) {
            org.Azkerash.riftfall.quest.QuestChains.advance(
                    record.getCompound("Quest"), "village_repairs");
            ContributionPayments.finish(npc, record);
            record.remove("Quest");
            record.remove("QuestId");
        }
        record.remove("Project");
        ConstructionSites.finished(npc, p);
        ArchitectProjects.dirty(npc);
        return true;
    }

    private Demolition() {}
}
