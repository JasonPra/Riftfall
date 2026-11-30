package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.treechop.TreeChopCompat;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** A bounded felling operation. Only a validated, single-trunk natural tree may be cut. */
final class Forestry {
    record Tree(BlockPos root, Block log, Block sapling, List<BlockPos> logs) {}

    static final Map<Block, Block> SAPLINGS =
            Map.of(
                    Blocks.OAK_LOG,
                    Blocks.OAK_SAPLING,
                    Blocks.BIRCH_LOG,
                    Blocks.BIRCH_SAPLING,
                    Blocks.SPRUCE_LOG,
                    Blocks.SPRUCE_SAPLING,
                    Blocks.ACACIA_LOG,
                    Blocks.ACACIA_SAPLING,
                    Blocks.JUNGLE_LOG,
                    Blocks.JUNGLE_SAPLING,
                    Blocks.CHERRY_LOG,
                    Blocks.CHERRY_SAPLING);

    static Tree tree(
            ServerLevel level, BlockPos root, WorkArea area, net.minecraft.nbt.CompoundTag permit) {
        var log = TreeChopCompat.original(level, root).getBlock();
        var sapling = SAPLINGS.get(log);
        if (sapling == null || !level.getBlockState(root.below()).is(BlockTags.DIRT)) return null;
        for (var d : Direction.Plane.HORIZONTAL)
            if (TreeChopCompat.original(level, root.relative(d)).is(log)) return null;
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        queue.add(root);
        boolean leaves = false;
        while (!queue.isEmpty()) {
            var p = queue.removeFirst();
            if (!seen.add(p)) continue;
            if (seen.size() > 32
                    || !area.contains(p.getX(), p.getY(), p.getZ())
                    || !level.hasChunkAt(p)
                    || Worksites.protectedBlock(level, p)
                    || level.getBlockEntity(p) != null && !TreeChopCompat.chopped(level, p))
                return null;
            if (level.structureManager()
                    .getStructureWithPieceAt(p, net.minecraft.tags.StructureTags.VILLAGE)
                    .isValid()) return null;
            for (var d : Direction.values()) {
                var next = p.relative(d);
                if (!level.hasChunkAt(next)) return null;
                var state = TreeChopCompat.original(level, next);
                if (state.is(log) && !seen.contains(next)) queue.add(next);
                if (state.is(BlockTags.LEAVES)
                        && state.hasProperty(LeavesBlock.PERSISTENT)
                        && !state.getValue(LeavesBlock.PERSISTENT)) leaves = true;
            }
        }
        return seen.size() >= 3 && leaves
                ? new Tree(
                        root.immutable(),
                        log,
                        sapling,
                        seen.stream()
                                .sorted(
                                        Comparator.comparingInt((BlockPos p) -> p.getY())
                                                .reversed())
                                .toList())
                : null;
    }

    static Tree find(ServerLevel level, WorkArea area, net.minecraft.nbt.CompoundTag permit) {
        int start = Math.floorMod(permit.getInt("ScanStart"), area.width() * area.depth());
        long cursor = permit.getLong("ScanCursor");
        for (int scanned = 0; scanned < WorkArea.SCAN_BUDGET; scanned++) {
            int column;
            int near = permit.getInt("NearCursor");
            if (near < 49 * 49) {
                permit.putInt("NearCursor", near + 1);
                int x = start % area.width() + near % 49 - 24,
                        z = start / area.width() + near / 49 - 24;
                if (x < 0 || x >= area.width() || z < 0 || z >= area.depth()) continue;
                column = z * area.width() + x;
            } else column = area.column(cursor++, start);
            int x = area.minX() + column % area.width(), z = area.minZ() + column / area.width();
            var probe = new BlockPos(x, area.minY(), z);
            if (!level.hasChunkAt(probe)) continue;
            int top =
                    level.getHeight(
                            net.minecraft.world.level.levelgen.Heightmap.Types
                                    .MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z);
            // Walk down a candidate trunk; never scan a full world's vertical height.
            for (int y = top; y >= Math.max(area.minY(), top - 32); y--) {
                var p = new BlockPos(x, y, z);
                if (!SAPLINGS.containsKey(TreeChopCompat.original(level, p).getBlock())) continue;
                if (!level.getBlockState(p.below()).is(BlockTags.DIRT)) continue;
                var tree = tree(level, p, area, permit);
                if (tree != null) {
                    permit.putLong("ScanCursor", cursor);
                    return tree;
                }
            }
        }
        permit.putLong("ScanCursor", cursor);
        return null;
    }

    static TreeChopCompat.Result chop(
            VillageResident npc,
            WorkerCargo cargo,
            Tree expected,
            WorkArea area,
            net.minecraft.nbt.CompoundTag permit) {
        var level = (ServerLevel) npc.level();
        var actual = tree(level, expected.root(), area, permit);
        if (actual == null
                || actual.log() != expected.log()
                || !new HashSet<>(actual.logs()).equals(new HashSet<>(expected.logs())))
            return TreeChopCompat.Result.BLOCKED;
        var tool = cargo.getItem(0);
        if (!tool.isEmpty()
                && (!(tool.getItem() instanceof AxeItem)
                        || tool.getMaxDamage() - tool.getDamageValue() < 1))
            return TreeChopCompat.Result.BLOCKED;
        int seed = -1;
        for (int i = 1; i < 9; i++)
            if (cargo.getItem(i).is(actual.sapling().asItem())) {
                seed = i;
                break;
            }
        if (seed < 0) return TreeChopCompat.Result.BLOCKED;
        var space = InventoryTransactions.copy(cargo, 9);
        if (!InventoryTransactions.add(
                space, new ItemStack(actual.log().asItem(), actual.logs().size()), 1))
            return TreeChopCompat.Result.BLOCKED;
        var result = TreeChopCompat.chop(npc, cargo, actual.root(), new HashSet<>(actual.logs()));
        if (result == TreeChopCompat.Result.FELLED) {
            cargo.getItem(seed).shrink(1);
            level.setBlock(actual.root(), actual.sapling().defaultBlockState(), 3);
            cargo.setChanged();
            npc.setVillagerXp(Math.max(1, npc.getVillagerXp()));
            org.Azkerash.riftfall.construction.NpcAccounts.worked(npc);
        }
        return result;
    }

    static boolean fell(
            VillageResident npc,
            WorkerCargo cargo,
            Tree expected,
            WorkArea area,
            net.minecraft.nbt.CompoundTag permit) {
        var level = (ServerLevel) npc.level();
        var actual = tree(level, expected.root(), area, permit);
        if (actual == null
                || actual.log() != expected.log()
                || !new HashSet<>(actual.logs()).equals(new HashSet<>(expected.logs())))
            return false;
        var tool = cargo.getItem(0);
        if (!tool.isEmpty()
                && (!(tool.getItem() instanceof AxeItem)
                        || tool.getMaxDamage() - tool.getDamageValue() < actual.logs().size()))
            return false;
        var destination = InventoryTransactions.copy(cargo, cargo.getContainerSize());
        int seed = -1;
        for (int i = 1; i < destination.size(); i++)
            if (destination.get(i).is(actual.sapling().asItem())) {
                seed = i;
                break;
            }
        if (seed < 0) return false;
        destination.get(seed).shrink(1);
        for (var p : actual.logs())
            for (var drop : Block.getDrops(level.getBlockState(p), level, p, null, npc, tool))
                if (!InventoryTransactions.add(destination, drop, 1)) return false;
        // All blocks, seed, durability and cargo capacity were checked before changing the world.
        for (var p : actual.logs()) level.removeBlock(p, false);
        level.setBlock(actual.root(), actual.sapling().defaultBlockState(), 3);
        InventoryTransactions.commit(cargo, destination);
        if (!tool.isEmpty())
            cargo.getItem(0)
                    .hurtAndBreak(
                            actual.logs().size(),
                            npc,
                            net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        cargo.setChanged();
        npc.setVillagerXp(Math.max(1, npc.getVillagerXp()));
        org.Azkerash.riftfall.construction.NpcAccounts.worked(npc);
        return true;
    }

    private Forestry() {}
}
