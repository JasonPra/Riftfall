package org.Azkerash.riftfall.gathering;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

import java.util.*;

/** Shared exact-component crafting grid planner. No ingredient is consumed while planning. */
final class CraftingPlan {
    record Grid(
            RecipeHolder<CraftingRecipe> recipe, List<ItemStack> cells, int width, int height) {}

    static Grid grid(ServerLevel level, Container stock, RecipeHolder<CraftingRecipe> holder) {
        var r = holder.value();
        int w = r instanceof ShapedRecipe s ? s.getWidth() : 3,
                h =
                        r instanceof ShapedRecipe s
                                ? s.getHeight()
                                : Math.max(1, (r.getIngredients().size() + 2) / 3);
        if (w > 3 || h > 3) return null;
        var cells = new ArrayList<ItemStack>();
        var supplies =
                org.Azkerash.riftfall.inventory.InventoryTransactions.copy(
                        stock, stock.getContainerSize());
        for (var ingredient : r.getIngredients()) {
            if (ingredient.isEmpty()) {
                cells.add(ItemStack.EMPTY);
                continue;
            }
            int slot = -1;
            for (int i = 0; i < supplies.size(); i++)
                if (!supplies.get(i).isEmpty() && ingredient.test(supplies.get(i))) {
                    slot = i;
                    break;
                }
            if (slot < 0) return null;
            cells.add(supplies.get(slot).copyWithCount(1));
            supplies.get(slot).shrink(1);
        }
        while (cells.size() < w * h) cells.add(ItemStack.EMPTY);
        return r.matches(CraftingInput.of(w, h, cells), level)
                ? new Grid(holder, List.copyOf(cells), w, h)
                : null;
    }
}
