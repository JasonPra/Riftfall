package org.Azkerash.riftfall.compat.settlement;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.dungeon.DungeonRank;
import dev.kubas.playersystem.gate.*;
import dev.kubas.playersystem.gate.layout.*;

import net.minecraft.core.*;

import org.junit.jupiter.api.Test;

class StructureSitesTest {
    @Test
    void platformChecksCoverNativeGroundCellsForEveryStyleRankAndFacing() {
        for (var rank : DungeonRank.values()) {
            for (var style : GateStyle.values()) {
                for (var facing :
                        new Direction[] {
                            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
                        }) {
                    var platform = StructureSites.platformFootprint(rank, style, facing);
                    var clearance = StructureSites.gateFootprint(rank, style, facing);
                    assertFalse(platform.isEmpty());
                    assertTrue(clearance.containsAll(platform));
                    if (style.isNew()) {
                        for (var part : GateLayout.parts(style, rank, 1234)) {
                            if (part.role() != GateRole.GROUND) {
                                continue;
                            }
                            var pos =
                                    BlockPos.ZERO
                                            .relative(facing.getClockWise(), part.u())
                                            .relative(facing, part.w());
                            assertTrue(
                                    platform.contains(
                                            new TerrainRules.Column(pos.getX(), pos.getZ())),
                                    style + " " + rank + " " + facing + " misses native ground");
                        }
                    }
                    for (int u = -2; u <= 2; u++) {
                        for (int w = -3; w <= 3; w++) {
                            var pos =
                                    BlockPos.ZERO
                                            .relative(facing.getClockWise(), u)
                                            .relative(facing, w);
                            assertTrue(
                                    clearance.contains(
                                            new TerrainRules.Column(pos.getX(), pos.getZ())));
                        }
                    }
                }
            }
        }
    }
}
