package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.SmithingWorkshop;
import org.Azkerash.riftfall.construction.NpcAccounts;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Physical shared-room inputs, actual furnace operations and exact recipe assembly. */
public final class SmithingGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident n;
    private Smithing.House h;

    public SmithingGoal(VillageResident n) {
        this.n = n;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean working(VillageResident n) {
        return ACTIVE.contains(n);
    }

    static boolean busy(VillageResident n) {
        return n.getPersistentData().contains("SmithRecipe")
                || n.getPersistentData().contains("SmithDeliver")
                || n.getPersistentData().contains("SmithRefuel")
                || n.getPersistentData().contains("SmithSmelt")
                || !new WorkerCargo(n).isEmpty();
    }

    private boolean safe() {
        return Smithing.profession(n)
                && !n.isBaby()
                && n.isAlive()
                && n.hurtTime == 0
                && n.getTarget() == null
                && n.getTradingPlayer() == null
                && !n.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)
                && (n.level().getDayTime() % 24000 < 12000 || busy(n));
    }

    @Override
    public boolean canUse() {
        if (!safe()) return false;
        h = Smithing.workplace(n);
        if (h == null) {
            WorkerLogistics.pause(n, "workplace");
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return safe() && h != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(n);
        WorkerLogistics.shift(n, true);
    }

    @Override
    public void stop() {
        ACTIVE.remove(n);
        WorkerLogistics.shift(n, false);
        n.getNavigation().stop();
    }

    private BlockPos at(BlockPos p) {
        return org.Azkerash.riftfall.construction.ArchitectProjects.worldPosition(h.building(), p);
    }

    private void status(String text) {
        n.getPersistentData().putString("GatherStatus", text);
    }

    private void need(Item item, int qty) {
        WorkerRequests.need(n, item, Math.clamp(qty, 1, 64));
    }

    private boolean pickup(WorkerCargo cargo, ItemStack wanted, int slot) {
        status("smith_collecting");
        StockChest bin = null;
        for (var candidate : h.room().bins()) {
            var free = HaulReservations.productionAvailable(n, candidate);
            for (int i = 0; i < free.getContainerSize(); i++)
                if (ItemStack.isSameItemSameComponents(free.getItem(i), wanted)
                        && free.getItem(i).getCount() >= wanted.getCount()) {
                    bin = candidate;
                    break;
                }
            if (bin != null) break;
        }
        if (bin == null) return false;
        if (!WorkerLogistics.approach(n, bin.getBlockPos(), 3)) return false;
        for (int i = 0; i < bin.getContainerSize(); i++)
            if (ItemStack.isSameItemSameComponents(bin.getItem(i), wanted)
                    && bin.getItem(i).getCount() >= wanted.getCount()) {
                var pack = InventoryTransactions.copy(cargo, 9);
                if (!InventoryTransactions.add(pack, wanted, slot)) return false;
                bin.getItem(i).shrink(wanted.getCount());
                bin.setChanged();
                InventoryTransactions.commit(cargo, pack);
                return true;
            }
        return false;
    }

    private boolean deliver(WorkerCargo cargo) {
        status("smith_delivering");
        var d = n.getPersistentData();
        boolean sale = d.getString("SmithDeliver").equals("SALE");
        var output = BuiltInItem(d.getString("SmithOutput"));
        for (int i = 0; i < 9; i++) {
            var s = cargo.getItem(i);
            if (s.isEmpty()) continue;
            var bin = sale && s.is(output) ? h.sales() : h.room().roomFor(s);
            if (bin == null) {
                status("smith_storage_full");
                return false;
            }
            if (!WorkerLogistics.approach(n, bin.getBlockPos(), 3)) return false;
            var copy = InventoryTransactions.copy(bin, bin.getContainerSize());
            if (!InventoryTransactions.add(copy, s)) return false;
            InventoryTransactions.commit(bin, copy);
            cargo.setItem(i, ItemStack.EMPTY);
            return false;
        }
        d.remove("SmithDeliver");
        d.remove("SmithOutput");
        int work = d.getInt("SmithWork");
        if (work >= 4) {
            NpcAccounts.contribution(n, work / 4);
            d.putInt("SmithWork", work % 4);
        }
        return true;
    }

    private static Item BuiltInItem(String id) {
        var key = ResourceLocation.tryParse(id);
        return key == null
                ? Items.AIR
                : net.minecraft.core.registries.BuiltInRegistries.ITEM.get(key);
    }

    private void finished(boolean sale, Item item) {
        var d = n.getPersistentData();
        d.putString("SmithDeliver", sale ? "SALE" : "SHARED");
        d.putString(
                "SmithOutput",
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());
        d.putInt("SmithWork", d.getInt("SmithWork") + 1);
        NpcAccounts.worked(n);
        n.setVillagerXp(Math.max(1, n.getVillagerXp()));
    }

    private boolean craft(WorkerCargo cargo) {
        status("smith_crafting");
        var l = (ServerLevel) n.level();
        var d = n.getPersistentData();
        var id = ResourceLocation.tryParse(d.getString("SmithRecipe"));
        var holder =
                id == null ? Optional.<RecipeHolder<?>>empty() : l.getRecipeManager().byKey(id);
        int w = d.getInt("SmithWidth"), height = d.getInt("SmithHeight");
        if (holder.isEmpty()
                || !(holder.get().value() instanceof CraftingRecipe recipe)
                || w < 1
                || height < 1
                || w * height > 9) {
            d.remove("SmithRecipe");
            finished(false, Items.AIR);
            return true;
        }
        var matrix = NonNullList.withSize(w * height, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(d.getCompound("SmithMatrix"), matrix, l.registryAccess());
        var input = CraftingInput.of(w, height, matrix);
        if (!recipe.matches(input, l)) {
            d.remove("SmithRecipe");
            finished(false, Items.AIR);
            return true;
        }
        var needed = new LinkedHashMap<ItemStack, Integer>();
        for (var cell : matrix) {
            if (cell.isEmpty()) continue;
            ItemStack key =
                    needed.keySet().stream()
                            .filter(k -> ItemStack.isSameItemSameComponents(k, cell))
                            .findFirst()
                            .orElse(cell);
            needed.merge(key, 1, Integer::sum);
        }
        for (var e : needed.entrySet()) {
            int have = 0;
            for (int i = 0; i < 9; i++)
                if (ItemStack.isSameItemSameComponents(cargo.getItem(i), e.getKey()))
                    have += cargo.getItem(i).getCount();
            if (have < e.getValue()) {
                if (h.room().source(e.getKey()) == null) {
                    need(e.getKey().getItem(), e.getValue() - have);
                    status("smith_materials");
                } else pickup(cargo, e.getKey().copyWithCount(1), 1);
                return true;
            }
        }
        if (!WorkerLogistics.approach(n, at(SmithingWorkshop.BENCH), 2.5)) return true;
        var pack = InventoryTransactions.copy(cargo, 9);
        for (var cell : matrix) {
            if (cell.isEmpty()) continue;
            for (var s : pack)
                if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, cell)) {
                    s.shrink(1);
                    break;
                }
        }
        var result = recipe.assemble(input, l.registryAccess());
        if (result.isEmpty() || !InventoryTransactions.add(pack, result, 1)) return true;
        for (var s : recipe.getRemainingItems(input))
            if (!InventoryTransactions.add(pack, s, 1)) return true;
        InventoryTransactions.commit(cargo, pack);
        d.remove("SmithRecipe");
        d.remove("SmithMatrix");
        finished(d.getBoolean("SmithSale"), result.getItem());
        n.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    private static boolean raw(ItemStack s) {
        return s.is(net.neoforged.neoforge.common.Tags.Items.ORES)
                || net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(s.getItem())
                        .getPath()
                        .startsWith("raw_");
    }

    private ItemStack fuel() {
        var view = h.room().view();
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < view.getContainerSize(); i++) {
                var s = view.getItem(i);
                if ((pass == 1 || s.is(ItemTags.COALS)) && AbstractFurnaceBlockEntity.isFuel(s))
                    return s.copyWithCount(1);
            }
        return ItemStack.EMPTY;
    }

    private boolean smelt(WorkerCargo cargo) {
        status("smith_smelting");
        var l = (ServerLevel) n.level();
        var d = n.getPersistentData();
        var pos = at(SmithingWorkshop.SMELTER);
        if (!(l.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)) {
            status("workplace");
            return true;
        }
        if (!furnace.getItem(1).isEmpty()
                && !AbstractFurnaceBlockEntity.isFuel(furnace.getItem(1))) {
            if (!WorkerLogistics.approach(n, pos, 3)) return true;
            var copy = InventoryTransactions.copy(cargo, 9);
            if (!InventoryTransactions.add(copy, furnace.getItem(1), 1)) return true;
            furnace.setItem(1, ItemStack.EMPTY);
            furnace.setChanged();
            InventoryTransactions.commit(cargo, copy);
            finished(false, Items.BUCKET);
            return true;
        }
        if (d.getBoolean("SmithRefuel")) {
            if (cargo.getItem(2).isEmpty()) {
                var chosen = fuel();
                if (chosen.isEmpty()) {
                    need(Items.COAL, 8);
                    return true;
                }
                pickup(cargo, chosen, 2);
                return true;
            }
            if (!WorkerLogistics.approach(n, pos, 3)) return true;
            if (furnace.getItem(1).isEmpty()) {
                furnace.setItem(1, cargo.removeItem(2, 1));
                furnace.setChanged();
                d.remove("SmithRefuel");
            }
            return true;
        }
        if (!furnace.getItem(2).isEmpty() && !d.contains("SmithSmelt")) {
            if (!WorkerLogistics.approach(n, pos, 3)) return true;
            var output = furnace.getItem(2).copy();
            var pack = InventoryTransactions.copy(cargo, 9);
            if (!InventoryTransactions.add(pack, output, 1)) return true;
            furnace.setItem(2, ItemStack.EMPTY);
            furnace.setChanged();
            InventoryTransactions.commit(cargo, pack);
            finished(false, output.getItem());
            return true;
        }
        if (d.contains("SmithSmelt")) {
            if (cargo.getItem(1).isEmpty()) {
                var key = BuiltInItem(d.getString("SmithSmelt"));
                var source = h.room().view();
                for (int i = 0; i < source.getContainerSize(); i++)
                    if (source.getItem(i).is(key)) {
                        pickup(
                                cargo,
                                source.getItem(i)
                                        .copyWithCount(Math.min(8, source.getItem(i).getCount())),
                                1);
                        return true;
                    }
                d.remove("SmithSmelt");
                return true;
            }
            if (furnace.getItem(1).isEmpty()
                    && !l.getBlockState(pos).getValue(AbstractFurnaceBlock.LIT)
                    && cargo.getItem(2).isEmpty()) {
                var fuel = fuel();
                if (fuel.isEmpty()) {
                    need(Items.COAL, 8);
                    status("smith_fuel");
                    return true;
                }
                pickup(cargo, fuel, 2);
                return true;
            }
            if (!WorkerLogistics.approach(n, pos, 3)) return true;
            var old = furnace.getItem(0);
            var supplied = cargo.getItem(1);
            var f = furnace.getItem(1);
            var carryFuel = cargo.getItem(2);
            if (!old.isEmpty()
                    && (!ItemStack.isSameItemSameComponents(old, supplied)
                            || old.getCount() >= old.getMaxStackSize())) return true;
            if (!carryFuel.isEmpty()
                    && !f.isEmpty()
                    && (!ItemStack.isSameItemSameComponents(f, carryFuel)
                            || f.getCount() >= f.getMaxStackSize())) return true;
            furnace.setItem(
                    0,
                    old.isEmpty()
                            ? supplied.copy()
                            : old.copyWithCount(old.getCount() + supplied.getCount()));
            if (!carryFuel.isEmpty())
                furnace.setItem(
                        1,
                        f.isEmpty()
                                ? carryFuel.copy()
                                : f.copyWithCount(f.getCount() + carryFuel.getCount()));
            cargo.setItem(1, ItemStack.EMPTY);
            cargo.setItem(2, ItemStack.EMPTY);
            furnace.setChanged();
            d.remove("SmithSmelt");
            NpcAccounts.worked(n);
            return true;
        }
        if (!furnace.getItem(0).isEmpty()) {
            if (furnace.getItem(1).isEmpty()
                    && !l.getBlockState(pos).getValue(AbstractFurnaceBlock.LIT)) {
                d.putBoolean("SmithRefuel", true);
                return true;
            }
            return false;
        }
        for (int i = 0; i < h.room().view().getContainerSize(); i++) {
            var s = h.room().view().getItem(i);
            if (!raw(s)) continue;
            var r =
                    l.getRecipeManager()
                            .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(s), l);
            if (r.isPresent()
                    && r.get()
                            .value()
                            .getResultItem(l.registryAccess())
                            .is(net.neoforged.neoforge.common.Tags.Items.INGOTS)) {
                d.putString(
                        "SmithSmelt",
                        net.minecraft.core.registries.BuiltInRegistries.ITEM
                                .getKey(s.getItem())
                                .toString());
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        if (n.tickCount % 10 != 0) return;
        var l = (ServerLevel) n.level();
        var d = n.getPersistentData();
        if (n.tickCount % 100 == 0) h = Smithing.workplace(n);
        if (h == null) {
            status("workplace");
            return;
        }
        var cargo = new WorkerCargo(n);
        if (d.contains("SmithDeliver")) {
            deliver(cargo);
            return;
        }
        if (d.contains("SmithRecipe")) {
            craft(cargo);
            return;
        }
        if (d.contains("SmithSmelt") || d.getBoolean("SmithRefuel")) {
            smelt(cargo);
            return;
        }
        if (!cargo.isEmpty()) {
            finished(false, Items.AIR);
            return;
        }
        var demand = Smithing.demand(n);
        if (Smithing.role(n) == 1)
            for (var item : Smithing.defaults(1))
                if (Smithing.standard(item)) demand.putIfAbsent(item, 0);
        for (var e : demand.entrySet()) {
            boolean standard = Smithing.standard(e.getKey());
            int stock =
                    standard
                            ? Smithing.stockFamily(h.sales(), e.getKey())
                            : Smithing.count(h.sales(), e.getKey());
            if (new ItemStack(e.getKey()).is(net.neoforged.neoforge.common.Tags.Items.INGOTS))
                stock = h.room().count(e.getKey());
            var available = HaulReservations.available(n, h.sales());
            if (new ItemStack(e.getKey()).is(net.neoforged.neoforge.common.Tags.Items.INGOTS)) {
                var aggregate =
                        new net.minecraft.world.SimpleContainer(h.room().view().getContainerSize());
                int offset = 0;
                for (var bin : h.room().bins()) {
                    var free = HaulReservations.productionAvailable(n, bin);
                    for (int k = 0; k < free.getContainerSize(); k++)
                        aggregate.setItem(offset++, free.getItem(k));
                }
                available = aggregate;
            }
            int outgoing =
                    Math.max(
                            0,
                            stock
                                    - (standard
                                            ? Smithing.stockFamily(available, e.getKey())
                                            : Smithing.count(available, e.getKey())));
            int exactRequest =
                    d.getCompound("SmithRestock")
                            .getInt(
                                    net.minecraft.core.registries.BuiltInRegistries.ITEM
                                            .getKey(e.getKey())
                                            .toString());
            int exactMissing = Math.max(0, exactRequest - Smithing.count(available, e.getKey()));
            if (exactMissing == 0
                    && SmithingPolicy.missing(
                                    SmithingPolicy.Role.values()[Smithing.role(n)],
                                    standard,
                                    e.getValue(),
                                    new SmithingPolicy.Stock(stock, outgoing, 0, 0))
                            == 0) {
                d.getCompound("SmithRestock")
                        .remove(
                                net.minecraft.core.registries.BuiltInRegistries.ITEM
                                        .getKey(e.getKey())
                                        .toString());
                continue;
            }
            // A player's explicit order retains its requested material; only routine stock
            // maintenance substitutes cheaper tiers during a resource shortage.
            var product =
                    exactMissing > 0
                            ? e.getKey()
                            : Smithing.substitute(e.getKey(), h.room().view());
            var plan = Smithing.recipe(l, h.room().view(), product, new HashSet<>(), 0);
            if (plan != null) {
                d.putString("SmithRecipe", plan.recipe().id().toString());
                d.putInt("SmithWidth", plan.width());
                d.putInt("SmithHeight", plan.height());
                var cells = NonNullList.withSize(plan.cells().size(), ItemStack.EMPTY);
                for (int i = 0; i < cells.size(); i++) cells.set(i, plan.cells().get(i));
                var tag = new CompoundTag();
                ContainerHelper.saveAllItems(tag, cells, l.registryAccess());
                d.put("SmithMatrix", tag);
                d.putBoolean(
                        "SmithSale",
                        plan.recipe().value().getResultItem(l.registryAccess()).is(product)
                                && !new ItemStack(product)
                                        .is(net.neoforged.neoforge.common.Tags.Items.INGOTS));
                return;
            }
            // Ingot shortages are supplied by real smelting below, not requests for
            // decorative iron blocks merely because a decompression recipe exists.
            if (new ItemStack(product).is(net.neoforged.neoforge.common.Tags.Items.INGOTS))
                continue;
            var recipes =
                    l.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                            .filter(r -> r.value().getResultItem(l.registryAccess()).is(product))
                            .toList();
            if (!recipes.isEmpty())
                for (var ingredient : recipes.getFirst().value().getIngredients()) {
                    if (ingredient.isEmpty()
                            || java.util.stream.IntStream.range(
                                            0, h.room().view().getContainerSize())
                                    .anyMatch(i -> ingredient.test(h.room().view().getItem(i))))
                        continue;
                    var candidates = ingredient.getItems();
                    if (candidates.length == 0) continue;
                    boolean wood =
                            Arrays.stream(candidates)
                                    .anyMatch(s -> s.is(ItemTags.PLANKS) || s.is(Items.STICK));
                    if (wood) {
                        Item logs = Items.OAK_LOG;
                        for (var store : WarehouseService.producerStores(l, h.village()))
                            for (int slot = 0; slot < store.getContainerSize(); slot++)
                                if (store.getItem(slot).is(ItemTags.LOGS))
                                    logs = store.getItem(slot).getItem();
                        need(logs, 8);
                    } else
                        need(
                                candidates[0].getItem(),
                                candidates[0].is(net.neoforged.neoforge.common.Tags.Items.INGOTS)
                                        ? 16
                                        : 5);
                }
            status("smith_materials");
        }
        if (Smithing.role(n) == 0) {
            if (smelt(cargo)) return;
            for (var store : WarehouseService.producerStores(l, h.village())) {
                if (h.room().bins().contains(store)) continue;
                for (int i = 0; i < store.getContainerSize(); i++) {
                    var s = store.getItem(i);
                    if (raw(s) && s.getCount() > 0) {
                        need(s.getItem(), Math.min(32, s.getCount()));
                        status("smith_ore_supply");
                        return;
                    }
                }
            }
            int ironShortage = Smithing.IRON_RESERVE - h.room().count(Items.IRON_INGOT);
            if (ironShortage > 0) need(Items.RAW_IRON, Math.min(32, ironShortage));
        }
        status("smith_idle");
    }
}
