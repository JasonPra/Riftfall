package org.Azkerash.riftfall.construction;

import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

import java.util.*;

public final class ConstructionMaterials {
    private static final Set<String> PLACEMENT =
            Set.of("facing", "axis", "half", "part", "type", "rotation", "hanging", "attachment");

    public static boolean matches(BlockState actual, BlockState target) {
        if (actual.getBlock() != target.getBlock()) {
            return false;
        }
        for (var property : target.getProperties()) {
            if (PLACEMENT.contains(property.getName())
                    && !actual.getValues().get(property).equals(target.getValues().get(property))) {
                return false;
            }
        }
        return true;
    }

    public static ItemStack material(BlockState state) {
        if (state.isAir()) {
            return ItemStack.EMPTY;
        }
        if (state.is(Blocks.JIGSAW)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.FARMLAND)) {
            return new ItemStack(Items.DIRT);
        }
        if (state.is(org.Azkerash.riftfall.justice.JusticeContent.BUNK.get())) {
            return state.getValue(BedBlock.PART) == BedPart.FOOT
                    ? new ItemStack(Items.GRAY_BED)
                    : ItemStack.EMPTY;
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

    public static int value(ItemStack stack) {
        var item = stack.getItem();
        if (item == Items.DIAMOND || item == Items.NETHERITE_INGOT) {
            return 32;
        }
        if (item == Items.IRON_INGOT || item == Items.GOLD_INGOT || item == Items.EMERALD) {
            return 12;
        }
        if (item instanceof DiggerItem) {
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
            return id.startsWith("netherite")
                    ? 160
                    : id.startsWith("diamond") ? 96 : id.startsWith("iron") ? 40 : 8;
        }
        if (item instanceof BlockItem block) {
            var b = block.getBlock();
            if (b == Blocks.IRON_BLOCK || b == Blocks.GOLD_BLOCK) {
                return 108;
            }
            if (b == Blocks.DIAMOND_BLOCK || b == Blocks.NETHERITE_BLOCK) {
                return 288;
            }
            if (b instanceof BaseEntityBlock) {
                return 8;
            }
            if (b.defaultBlockState().is(net.minecraft.tags.BlockTags.LOGS)) {
                return 3;
            }
            return 2;
        }
        return 4;
    }

    public static int durability(ItemStack stack) {
        return stack.getItem() instanceof DiggerItem
                ? Math.max(0, stack.getMaxDamage() - stack.getDamageValue())
                : 0;
    }

    private ConstructionMaterials() {}
}
