package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

import java.util.*;

/** Free, drop-free temporary scaffold lifts, walkways and stepped exterior access. */
final class ArchitectScaffolding {
    static ListTag plan(Mob npc, CompoundTag project) {
        if (project.contains("Scaffold")) return project.getList("Scaffold", Tag.TAG_COMPOUND);
        var result = new ListTag();
        var t = ArchitectProjects.template(npc, project);
        var bounds =
                t.getBoundingBox(
                        new net.minecraft.world.level.levelgen.structure.templatesystem
                                        .StructurePlaceSettings()
                                .setRotation(Rotation.valueOf(project.getString("Rotation"))),
                        BlockPos.of(project.getLong("Origin")));
        // Small ground-level repairs do not need a frame.
        int top = bounds.maxY() - 3;
        if (!project.contains("Inline") && top > bounds.minY() + 1) {
            var positions = new LinkedHashMap<BlockPos, Boolean>();
            int base = bounds.minY();
            var inner =
                    ring(
                            bounds.minX() - 2,
                            bounds.minZ() - 2,
                            bounds.maxX() + 2,
                            bounds.maxZ() + 2,
                            base);
            var outer =
                    ring(
                            bounds.minX() - 3,
                            bounds.minZ() - 3,
                            bounds.maxX() + 3,
                            bounds.maxZ() + 3,
                            base);
            // Ground the four timber uprights before adding decks.
            for (int x : new int[] {bounds.minX() - 2, bounds.maxX() + 2})
                for (int z : new int[] {bounds.minZ() - 2, bounds.maxZ() + 2}) {
                    int ground = base - 1;
                    while (ground > base - 9
                            && npc.level().getBlockState(new BlockPos(x, ground, z)).isAir())
                        ground--;
                    for (int y = ground + 1; y <= base; y++)
                        positions.put(new BlockPos(x, y, z), true);
                }
            // Add each lift, its grounded uprights and working deck as construction rises.
            for (int y = base; y <= top; y += 3) {
                int requiredSteps = (y - base) * 3;
                for (int i = 0; i <= requiredSteps + 2; i++) {
                    var p = outer.get(i % outer.size());
                    positions.put(new BlockPos(p.getX(), base + i / 3, p.getZ()), false);
                }
                for (int x : new int[] {bounds.minX() - 1, bounds.maxX() + 1})
                    for (int z : new int[] {bounds.minZ() - 1, bounds.maxZ() + 1})
                        for (int py = Math.max(base, y - 2); py <= y; py++)
                            positions.put(new BlockPos(x, py, z), true);
                for (var p : inner) positions.put(new BlockPos(p.getX(), y, p.getZ()), false);
            }
            for (var e : positions.entrySet()) {
                var n = new CompoundTag();
                n.putLong("Pos", e.getKey().asLong());
                // Uprights use fences except where a walkway crosses them.
                n.putBoolean("Post", e.getValue());
                result.add(n);
            }
        }
        project.put("Scaffold", result);
        ArchitectProjects.dirty(npc);
        return result;
    }

    private static List<BlockPos> ring(int x0, int z0, int x1, int z1, int y) {
        var r = new ArrayList<BlockPos>();
        for (int x = x0; x <= x1; x++) r.add(new BlockPos(x, y, z0));
        for (int z = z0 + 1; z <= z1; z++) r.add(new BlockPos(x1, y, z));
        for (int x = x1 - 1; x >= x0; x--) r.add(new BlockPos(x, y, z1));
        for (int z = z1 - 1; z > z0; z--) r.add(new BlockPos(x0, y, z));
        return r;
    }

    static boolean build(Mob npc, CompoundTag p, net.minecraft.world.Container stock, int targetY) {
        var entries = plan(npc, p);
        int base = BlockPos.of(p.getLong("Origin")).getY();
        // A ground-level lift is enough until the next building layer needs more height.
        int lift = base + Math.max(0, (targetY - base - 1) / 3) * 3;
        for (int i = p.getInt("ScaffoldCursor"); i < entries.size(); i++) {
            var n = entries.getCompound(i);
            var pos = BlockPos.of(n.getLong("Pos"));
            if (pos.getY() > lift) return true;
            if (n.getBoolean("Placed")) {
                p.putInt("ScaffoldCursor", i + 1);
                continue;
            }
            if (!npc.level().hasChunkAt(pos)) return false;
            var actual = npc.level().getBlockState(pos);
            if (!org.Azkerash.riftfall.compat.worldgen.VillageRoads.natural(actual)
                    || !actual.getFluidState().isEmpty()
                    || npc.level().getBlockEntity(pos) != null) {
                p.putString(
                        "Missing", "clear the exterior scaffold frame at " + pos.toShortString());
                return false;
            }
            if (!ConstructionAccess.approach(npc, pos)) return false;
            var state = ConstructionContent.SCAFFOLD.get().defaultBlockState();
            n.put("Original", NbtUtils.writeBlockState(actual));
            if (npc.level().setBlock(pos, state, 3)) {
                NpcAccounts.worked(npc);
                n.putBoolean("Placed", true);
                p.putInt("ScaffoldCursor", i + 1);
                p.putString("Missing", "");
                npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                ArchitectProjects.dirty(npc);
            }
            return false;
        }
        return true;
    }

    static boolean dismantle(Mob npc, CompoundTag p, net.minecraft.world.Container stock) {
        var entries = plan(npc, p);
        for (int i = entries.size() - 1; i >= 0; i--) {
            var n = entries.getCompound(i);
            if (!n.getBoolean("Placed")) continue;
            var pos = BlockPos.of(n.getLong("Pos"));
            if (!npc.level().hasChunkAt(pos)) return false;
            var block = ConstructionContent.SCAFFOLD.get();
            if (npc.level().getBlockState(pos).is(block)) {
                if (!ConstructionAccess.approach(npc, pos)) return false;
                var original =
                        n.contains("Original")
                                ? NbtUtils.readBlockState(
                                        npc.level()
                                                .holderLookup(
                                                        net.minecraft.core.registries.Registries
                                                                .BLOCK),
                                        n.getCompound("Original"))
                                : Blocks.AIR.defaultBlockState();
                npc.level().setBlock(pos, original, 3);
                npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            n.putBoolean("Placed", false);
            n.putBoolean("Removed", true);
            ArchitectProjects.dirty(npc);
            return false;
        }
        return true;
    }

    private ArchitectScaffolding() {}
}
