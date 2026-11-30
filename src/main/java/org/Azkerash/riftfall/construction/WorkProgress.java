package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.*;

/**
 * Per-block completion survives traversal changes, crew changes, saves and legacy cursor migration.
 */
final class WorkProgress {
    static final int WAIT = -1, COMPLETE = -2;

    private record Layout(
            List<BuildSequence.Cell> cells,
            int[] solo,
            int[] team,
            int[] soloDown,
            int[] teamDown,
            int[] sides) {}

    private static final Map<StructureTemplate, Layout> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static Layout layout(StructureTemplate t) {
        return CACHE.computeIfAbsent(
                t,
                template -> {
                    var cells =
                            ArchitectConstruction.blocks(template).stream()
                                    .map(
                                            b ->
                                                    new BuildSequence.Cell(
                                                            b.pos().getX(),
                                                            b.pos().getY(),
                                                            b.pos().getZ(),
                                                            b.state()
                                                                            .is(
                                                                                    org.Azkerash
                                                                                            .riftfall
                                                                                            .justice
                                                                                            .JusticeContent
                                                                                            .VAULT
                                                                                            .get())
                                                                    ? 1
                                                                    : 0))
                                    .toList();
                    int min = cells.stream().mapToInt(BuildSequence.Cell::x).min().orElse(0),
                            max = cells.stream().mapToInt(BuildSequence.Cell::x).max().orElse(0);
                    int[] sides = new int[cells.size()];
                    for (int i = 0; i < sides.length; i++)
                        sides[i] = cells.get(i).x() * 2 <= min + max ? 0 : 1;
                    return new Layout(
                            cells,
                            BuildSequence.order(cells, false),
                            BuildSequence.order(cells, true),
                            BuildSequence.order(cells, false, true),
                            BuildSequence.order(cells, true, true),
                            sides);
                });
    }

    static BitSet done(CompoundTag p) {
        if (p.contains("WorkDone")) return BitSet.valueOf(p.getLongArray("WorkDone"));
        var done = new BitSet();
        done.set(0, Math.max(0, p.getInt("Cursor")));
        return done;
    }

    private static void save(Mob npc, CompoundTag p, BitSet done) {
        p.putLongArray("WorkDone", done.toLongArray());
        p.putInt("Cursor", done.nextClearBit(0));
        ArchitectProjects.dirty(npc);
    }

    static int next(Mob npc, CompoundTag p, StructureTemplate t) {
        var layout = layout(t);
        var blocks = ArchitectConstruction.blocks(t);
        var done = done(p);
        boolean team = ArchitectTeam.other(npc) != null;
        int side = ArchitectTeam.leader(npc) ? 0 : 1;
        int layer = Integer.MIN_VALUE, stage = -1, checked = 0;
        for (int index :
                Demolition.teardown(p)
                        ? (team ? layout.teamDown() : layout.soloDown())
                        : (team ? layout.team() : layout.solo())) {
            if (done.get(index)) continue;
            var cell = layout.cells().get(index);
            if (layer != Integer.MIN_VALUE && (cell.y() != layer || cell.stage() != stage)) {
                save(npc, p, done);
                return WAIT;
            }
            var entry = blocks.get(index);
            var pos = ArchitectProjects.position(p, entry.pos());
            if (!npc.level().hasChunkAt(pos)) {
                save(npc, p, done);
                return WAIT;
            }
            if ((!p.getBoolean("Renovation") && entry.state().isAir())
                    || ArchitectProjects.matches(npc, p, entry, pos)) {
                done.set(index);
                if (++checked >= 512) {
                    save(npc, p, done);
                    return WAIT;
                }
                continue;
            }
            if (layer == Integer.MIN_VALUE) {
                layer = cell.y();
                stage = cell.stage();
            }
            if (!team || layout.sides()[index] == side) {
                save(npc, p, done);
                return index;
            }
        }
        save(npc, p, done);
        return done.nextClearBit(0) >= blocks.size() ? COMPLETE : WAIT;
    }

    static void placed(Mob npc, CompoundTag p, int index) {
        var done = done(p);
        done.set(index);
        save(npc, p, done);
        var work = p.getCompound("CrewWork");
        work.putInt(npc.getStringUUID(), work.getInt(npc.getStringUUID()) + 1);
        p.put("CrewWork", work);
    }

    private WorkProgress() {}
}
