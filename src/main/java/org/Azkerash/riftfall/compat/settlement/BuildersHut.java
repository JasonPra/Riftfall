package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

import org.Azkerash.riftfall.association.AssociationBlocks;
import org.Azkerash.riftfall.economy.VillageEconomy;

import java.util.function.BiConsumer;

/** An architect's workshop with a material chest, tool bench, drafting desk and covered porch. */
public final class BuildersHut {
    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        class Build {
            void set(int x, int y, int z, Block block) {
                set(x, y, z, block.defaultBlockState());
            }

            void set(int x, int y, int z, BlockState state) {
                sink.accept(base.offset(x, y, z), state);
            }
        }
        var b = new Build();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 8; z++) {
                b.set(x, -1, z, Blocks.COBBLESTONE);
                for (int y = 0; y <= 7; y++) {
                    b.set(x, y, z, Blocks.AIR);
                }
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                b.set(x, -1, z, Blocks.SPRUCE_PLANKS);
                if (Math.abs(x) == 5 || Math.abs(z) == 5) {
                    for (int y = 0; y <= 3; y++) {
                        b.set(
                                x,
                                y,
                                z,
                                Math.abs(x) == 5 && Math.abs(z) == 5
                                        ? Blocks.SPRUCE_LOG
                                        : y == 0
                                                ? Blocks.COBBLESTONE
                                                : AssociationBlocks.LIME_PLASTER.get());
                    }
                }
            }
        }
        for (int x = -6; x <= 6; x++) {
            int y = 6 - (Math.abs(x) + 1) / 2;
            for (int z = -6; z <= 6; z++) {
                b.set(
                        x,
                        y,
                        z,
                        x == 0
                                ? Blocks.SPRUCE_SLAB.defaultBlockState()
                                : Blocks.SPRUCE_STAIRS
                                        .defaultBlockState()
                                        .setValue(
                                                StairBlock.FACING,
                                                x < 0 ? Direction.EAST : Direction.WEST));
            }
            if (Math.abs(x) <= 5) {
                for (int yy = 4; yy < y; yy++) {
                    for (int z : new int[] {-5, 5}) {
                        b.set(x, yy, z, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
        }
        for (int y = 0; y <= 1; y++) {
            b.set(
                    0,
                    y,
                    5,
                    Blocks.SPRUCE_DOOR
                            .defaultBlockState()
                            .setValue(DoorBlock.FACING, Direction.SOUTH)
                            .setValue(
                                    DoorBlock.HALF,
                                    y == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        }
        for (int x : new int[] {-5, 5}) {
            for (int y = 1; y <= 2; y++) {
                b.set(x, y, 1, Blocks.GLASS_PANE);
            }
        }
        b.set(3, 0, -2, VillageEconomy.STOCK.get());
        b.set(3, 0, -3, Blocks.BARREL);
        b.set(3, 0, -4, Blocks.CRAFTING_TABLE);
        b.set(-3, 0, -3, org.Azkerash.riftfall.construction.ConstructionContent.TABLE.get());
        b.set(-2, 0, -3, Blocks.LECTERN);
        b.set(-4, 0, -3, Blocks.SPRUCE_PLANKS);
        b.set(-4, 1, -3, Blocks.LANTERN);
        for (int y = 3; y <= 5; y++) b.set(0, y, -4, Blocks.CHAIN);
        b.set(0, 2, -4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int x : new int[] {-4, 4}) {
            for (int y = 0; y <= 2; y++) {
                b.set(x, y, 7, Blocks.SPRUCE_FENCE);
            }
        }
        for (int x = -4; x <= 4; x++) {
            b.set(x, 3, 7, Blocks.SPRUCE_SLAB);
        }
        b.set(
                0,
                2,
                6,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
    }

    private BuildersHut() {}
}
