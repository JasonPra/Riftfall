package org.Azkerash.riftfall.gathering;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;

import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Data-driven stone/glass recipes and short prerequisite chains, backed by real inventories. */
final class Masonry {
    record Choice(
            ResourceLocation recipe,
            boolean smelt,
            ItemStack input,
            List<ItemStack> matrix,
            int width,
            int height) {
        Choice(ResourceLocation recipe, boolean smelt, ItemStack input) {
            this(recipe, smelt, input, List.of(), 0, 0);
        }
    }

    static boolean material(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item).getPath();
        return MaterialOrders.category(item) == MaterialOrders.Category.MASONRY
                || id.contains("glass")
                || item == Items.CLAY
                || item == Items.CLAY_BALL
                || item == Items.BRICK;
    }

    static boolean primary(CraftingRecipe r) {
        int stone = 0, total = 0;
        for (var ingredient : r.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            total++;
            if (Arrays.stream(ingredient.getItems()).anyMatch(s -> material(s.getItem()))) stone++;
        }
        return total > 0 && stone * 2 >= total;
    }

    static boolean owns(ServerLevel level, Item item) {
        if (material(item)) return true;
        if (level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING).stream()
                .anyMatch(h -> h.value().getResultItem(level.registryAccess()).is(item)))
            return true;
        return level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .anyMatch(
                        h ->
                                h.value().getResultItem(level.registryAccess()).is(item)
                                        && (primary(h.value())
                                                || material(
                                                        h.value()
                                                                .getResultItem(
                                                                        level.registryAccess())
                                                                .getItem())));
    }

    static Map<Item, Integer> demands(ServerLevel level, long village) {
        var out = new LinkedHashMap<Item, Integer>();
        for (var record :
                ConstructionSites.records(VillageConstructionData.get(level).village(village)))
            for (var tag : record.getCompound("Project").getList("Orders", Tag.TAG_COMPOUND)) {
                var order = (CompoundTag) tag;
                if (order.getBoolean("Done")) continue;
                for (var need : MaterialOrders.needs(order))
                    if (owns(level, need.item()))
                        out.merge(need.item(), need.required(), Integer::sum);
            }
        return out;
    }

    static Choice choose(ServerLevel level, Container stock, long village) {
        var demand = demands(level, village);
        if (demand.isEmpty()) {
            demand.put(Items.STONE, 32);
            demand.put(Items.STONE_BRICKS, 32);
        }
        for (var need : demand.entrySet()) {
            int have = 0;
            for (int i = 0; i < stock.getContainerSize(); i++)
                if (stock.getItem(i).is(need.getKey())) have += stock.getItem(i).getCount();
            if (have >= Math.min(256, need.getValue())) continue;
            var choice = forItem(level, stock, need.getKey(), new HashSet<>(), 0);
            if (choice != null) return choice;
        }
        return null;
    }

    private static Choice grid(
            ServerLevel level, Container stock, RecipeHolder<CraftingRecipe> holder) {
        var r = holder.value();
        int w = r instanceof ShapedRecipe s ? s.getWidth() : 3,
                h =
                        r instanceof ShapedRecipe s
                                ? s.getHeight()
                                : Math.max(1, (r.getIngredients().size() + 2) / 3);
        if (w > 3 || h > 3) return null;
        var matrix = new ArrayList<ItemStack>();
        var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
        for (var ingredient : r.getIngredients()) {
            if (ingredient.isEmpty()) {
                matrix.add(ItemStack.EMPTY);
                continue;
            }
            int slot = -1;
            for (int i = 0; i < supplies.size(); i++)
                if (!supplies.get(i).isEmpty() && ingredient.test(supplies.get(i))) {
                    slot = i;
                    break;
                }
            if (slot < 0) return null;
            matrix.add(supplies.get(slot).copyWithCount(1));
            supplies.get(slot).shrink(1);
        }
        while (matrix.size() < w * h) matrix.add(ItemStack.EMPTY);
        var input = CraftingInput.of(w, h, matrix);
        if (!r.matches(input, level)) return null;
        return new Choice(holder.id(), false, ItemStack.EMPTY, List.copyOf(matrix), w, h);
    }

    private static Choice forItem(
            ServerLevel level, Container stock, Item item, Set<Item> seen, int depth) {
        if (depth > 4 || !seen.add(item)) return null;
        var singles = new ArrayList<RecipeHolder<?>>();
        singles.addAll(level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING));
        singles.addAll(level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING));
        for (var holder : singles) {
            var r = holder.value();
            if (!r.getResultItem(level.registryAccess()).is(item) || r.getIngredients().isEmpty())
                continue;
            var ingredient = r.getIngredients().getFirst();
            for (int i = 0; i < stock.getContainerSize(); i++)
                if (!stock.getItem(i).isEmpty() && ingredient.test(stock.getItem(i)))
                    return new Choice(
                            holder.id(),
                            r.getType() == RecipeType.SMELTING,
                            stock.getItem(i).copyWithCount(1));
        }
        var crafting =
                level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                        .filter(
                                h ->
                                        h.value().getResultItem(level.registryAccess()).is(item)
                                                && (primary(h.value())
                                                        || material(
                                                                h.value()
                                                                        .getResultItem(
                                                                                level
                                                                                        .registryAccess())
                                                                        .getItem())))
                        .toList();
        for (var holder : crafting) {
            var plan = grid(level, stock, holder);
            if (plan != null) return plan;
        }
        var all = new ArrayList<RecipeHolder<?>>();
        all.addAll(singles);
        all.addAll(crafting);
        for (var holder : all) {
            var r = holder.value();
            if (!r.getResultItem(level.registryAccess()).is(item)) continue;
            var trial = InventoryTransactions.copy(stock, stock.getContainerSize());
            for (var ingredient : r.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                int present = -1;
                for (int i = 0; i < trial.size(); i++)
                    if (!trial.get(i).isEmpty() && ingredient.test(trial.get(i))) {
                        present = i;
                        break;
                    }
                if (present >= 0) {
                    trial.get(present).shrink(1);
                    continue;
                }
                for (var input : ingredient.getItems()) {
                    var choice =
                            forItem(level, stock, input.getItem(), new HashSet<>(seen), depth + 1);
                    if (choice != null) return choice;
                }
            }
        }
        return null;
    }

    static Map<Item, Integer> missing(ServerLevel level, Container stock, long village) {
        var out = new LinkedHashMap<Item, Integer>();
        var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
        for (var need : demands(level, village).entrySet())
            leaves(
                    level,
                    need.getKey(),
                    Math.min(256, need.getValue()),
                    supplies,
                    out,
                    new HashSet<>(),
                    0);
        return out;
    }

    private static void leaves(
            ServerLevel level,
            Item item,
            int quantity,
            List<ItemStack> supplies,
            Map<Item, Integer> out,
            Set<Item> seen,
            int depth) {
        for (var s : supplies)
            if (s.is(item)) {
                int n = Math.min(quantity, s.getCount());
                s.shrink(n);
                quantity -= n;
                if (quantity == 0) return;
            }
        if (depth > 5 || !seen.add(item)) {
            out.merge(item, quantity, Integer::sum);
            return;
        }
        var recipes = new ArrayList<RecipeHolder<?>>();
        recipes.addAll(level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING));
        recipes.addAll(level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING));
        recipes.addAll(
                level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                        .filter(
                                h ->
                                        primary(h.value())
                                                || material(
                                                        h.value()
                                                                .getResultItem(
                                                                        level.registryAccess())
                                                                .getItem()))
                        .toList());
        var found =
                recipes.stream()
                        .filter(h -> h.value().getResultItem(level.registryAccess()).is(item))
                        .findFirst();
        if (found.isEmpty()) {
            out.merge(item, quantity, Integer::sum);
            return;
        }
        var r = found.get().value();
        int batches =
                (quantity + r.getResultItem(level.registryAccess()).getCount() - 1)
                        / r.getResultItem(level.registryAccess()).getCount();
        for (var ingredient : r.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            var choices = ingredient.getItems();
            if (choices.length == 0) continue;
            Item chosen = choices[0].getItem();
            for (var candidate : choices)
                if (supplies.stream().anyMatch(s -> s.is(candidate.getItem()) && !s.isEmpty())) {
                    chosen = candidate.getItem();
                    break;
                }
            leaves(level, chosen, batches, supplies, out, new HashSet<>(seen), depth + 1);
        }
    }

    private Masonry() {}
}
