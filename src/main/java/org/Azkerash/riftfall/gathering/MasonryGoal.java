package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.MasonsQuarry;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Carries actual inputs to the cutter/furnace, then carries outputs back into the stockroom. */
public final class MasonryGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private StockChest stock;

    public MasonryGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean profession(VillageResident npc) {
        return npc.getVillagerData().getProfession() == VillagerProfession.MASON;
    }

    public static boolean working(VillageResident npc) {
        return ACTIVE.contains(npc);
    }

    static BlockPos station(VillageResident npc) {
        return npc.getBrain()
                .getMemory(MemoryModuleType.JOB_SITE)
                .filter(
                        p ->
                                p.dimension() == npc.level().dimension()
                                        && npc.level().hasChunkAt(p.pos())
                                        && npc.level()
                                                .getBlockState(p.pos())
                                                .is(Blocks.STONECUTTER))
                .map(GlobalPos::pos)
                .orElse(null);
    }

    static CompoundTag building(VillageResident npc) {
        return VillageConstructionData.get((ServerLevel) npc.level())
                .village(npc.getPersistentData().getLong("WorkerVillage"))
                .getCompound("Buildings")
                .getCompound("masons_quarry");
    }

    public static StockChest workplace(VillageResident npc) {
        var p = station(npc);
        return p == null ? null : ProductionWorkplaces.stock(npc, p, "masons_quarry");
    }

    private boolean shift() {
        return profession(npc)
                && !npc.isBaby()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && npc.getTradingPlayer() == null
                && !npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)
                && npc.level().getDayTime() % 24000 < 12000
                && npc.level().getGameTime() >= npc.getPersistentData().getLong("GatherRetry")
                && station(npc) != null;
    }

    @Override
    public boolean canUse() {
        if (!shift()) return false;
        stock = workplace(npc);
        if (stock == null) {
            WorkerLogistics.pause(npc, "workplace");
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.isAlive() && shift();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
    }

    @Override
    public void stop() {
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var level = (ServerLevel) npc.level();
        if (npc.tickCount % 100 == 0) stock = workplace(npc);
        if (stock == null || level.getBlockEntity(stock.getBlockPos()) != stock) {
            WorkerLogistics.pause(npc, "workplace");
            return;
        }
        QuarryStaff.tick(npc, stock);
        var cargo = new WorkerCargo(npc);
        var data = npc.getPersistentData();
        var b = building(npc);
        if (MasonCrushing.tick(npc, stock, cargo, b)) return;
        var furnacePos = QuarryGenerator.at(b, MasonsQuarry.FURNACE);
        if (!(level.getBlockEntity(furnacePos) instanceof AbstractFurnaceBlockEntity furnace)) {
            WorkerLogistics.pause(npc, "workplace");
            return;
        }
        if (data.getBoolean("MasonRefuel")) {
            if (cargo.getItem(2).isEmpty()) {
                data.remove("MasonRefuel");
                return;
            }
            if (!WorkerLogistics.approach(npc, furnacePos, 3)) return;
            var fuel = furnace.getItem(1);
            var supplied = cargo.getItem(2);
            if (!fuel.isEmpty()
                    && (!ItemStack.isSameItemSameComponents(fuel, supplied)
                            || fuel.getCount() + supplied.getCount() > fuel.getMaxStackSize()))
                return;
            furnace.setItem(
                    1,
                    fuel.isEmpty()
                            ? supplied.copy()
                            : fuel.copyWithCount(fuel.getCount() + supplied.getCount()));
            furnace.setChanged();
            cargo.setItem(2, ItemStack.EMPTY);
            cargo.setChanged();
            data.remove("MasonRefuel");
            return;
        }
        if (!furnace.getItem(0).isEmpty()
                && furnace.getItem(1).isEmpty()
                && !level.getBlockState(furnacePos).getValue(AbstractFurnaceBlock.LIT)) {
            if (!cargo.getItem(2).isEmpty()) {
                data.putBoolean("MasonRefuel", true);
                return;
            }
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
            int fuel = -1;
            for (int i = 0; i < supplies.size(); i++)
                if (supplies.get(i).is(net.minecraft.tags.ItemTags.COALS)) {
                    fuel = i;
                    break;
                }
            if (fuel < 0) {
                WorkerRequests.need(npc, Items.COAL, 8);
                WorkerLogistics.pause(npc, "fuel");
                return;
            }
            cargo.setItem(2, supplies.get(fuel).copyWithCount(1));
            supplies.get(fuel).shrink(1);
            InventoryTransactions.commit(stock, supplies);
            cargo.setChanged();
            WorkerRequests.supplied(npc, Items.COAL);
            data.putBoolean("MasonRefuel", true);
            return;
        }
        if (!data.contains("MasonRecipe") && !cargo.getItem(0).isEmpty()) {
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
            if (!InventoryTransactions.add(supplies, cargo.getItem(0))) {
                WorkerLogistics.pause(npc, "stockroom_full");
                return;
            }
            InventoryTransactions.commit(stock, supplies);
            cargo.setItem(0, ItemStack.EMPTY);
            cargo.setChanged();
            return;
        }
        if (!data.contains("MasonRecipe") && WorkerLogistics.carrying(cargo)) {
            if (WorkerLogistics.unload(npc, cargo, stock, stock.getBlockPos())) {
                int work = data.getInt("MasonCraftWork");
                if (work >= 4) {
                    NpcAccounts.contribution(npc, work / 4);
                    data.putInt("MasonCraftWork", work % 4);
                }
            }
            return;
        }
        if (data.contains("MasonRecipe")) {
            var id = ResourceLocation.tryParse(data.getString("MasonRecipe"));
            var holder =
                    id == null
                            ? Optional.<RecipeHolder<?>>empty()
                            : level.getRecipeManager().byKey(id);
            if (holder.isEmpty()) {
                data.remove("MasonRecipe");
                return;
            }
            if (data.getBoolean("MasonCraft")) {
                int width = data.getInt("MasonWidth"), height = data.getInt("MasonHeight");
                if (!(holder.get().value() instanceof CraftingRecipe recipe)
                        || width < 1
                        || width > 3
                        || height < 1
                        || height > 3) {
                    data.remove("MasonRecipe");
                    return;
                }
                var matrix = NonNullList.withSize(width * height, ItemStack.EMPTY);
                net.minecraft.world.ContainerHelper.loadAllItems(
                        data.getCompound("MasonMatrix"), matrix, level.registryAccess());
                var input = CraftingInput.of(width, height, matrix);
                if (!recipe.matches(input, level)) {
                    data.remove("MasonRecipe");
                    return;
                }
                var table = QuarryGenerator.at(b, new BlockPos(3, 1, 2));
                if (!level.getBlockState(table).is(Blocks.CRAFTING_TABLE)
                        || !WorkerLogistics.approach(npc, table, 2.5)) return;
                var pack = InventoryTransactions.copy(cargo, 9);
                for (var cell : matrix) {
                    if (cell.isEmpty()) continue;
                    int slot = -1;
                    for (int i = 0; i < 9; i++)
                        if (!pack.get(i).isEmpty()
                                && ItemStack.isSameItemSameComponents(pack.get(i), cell)) {
                            slot = i;
                            break;
                        }
                    if (slot < 0) {
                        data.remove("MasonRecipe");
                        return;
                    }
                    pack.get(slot).shrink(1);
                }
                var result = recipe.assemble(input, level.registryAccess());
                if (result.isEmpty() || !InventoryTransactions.add(pack, result, 1)) return;
                for (var remainder : recipe.getRemainingItems(input))
                    if (!remainder.isEmpty() && !InventoryTransactions.add(pack, remainder, 1))
                        return;
                InventoryTransactions.commit(cargo, pack);
                data.remove("MasonRecipe");
                data.remove("MasonMatrix");
                data.putInt("MasonCraftWork", data.getInt("MasonCraftWork") + 1);
                NpcAccounts.worked(npc);
                npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                return;
            }
            if (data.getBoolean("MasonSmelt")) {
                if (!WorkerLogistics.approach(npc, furnacePos, 3)) return;
                var input = cargo.getItem(1);
                var fuel = cargo.getItem(2);
                var old = furnace.getItem(0);
                if (!old.isEmpty()
                        && (!ItemStack.isSameItemSameComponents(old, input)
                                || old.getCount() + input.getCount() > old.getMaxStackSize()))
                    return;
                var fuelSlot = furnace.getItem(1);
                if (!fuel.isEmpty()
                        && !fuelSlot.isEmpty()
                        && (!ItemStack.isSameItemSameComponents(fuelSlot, fuel)
                                || fuelSlot.getCount() + fuel.getCount()
                                        > fuelSlot.getMaxStackSize())) return;
                furnace.setItem(
                        0,
                        old.isEmpty()
                                ? input.copy()
                                : old.copyWithCount(old.getCount() + input.getCount()));
                if (!fuel.isEmpty())
                    furnace.setItem(
                            1,
                            fuelSlot.isEmpty()
                                    ? fuel.copy()
                                    : fuelSlot.copyWithCount(
                                            fuelSlot.getCount() + fuel.getCount()));
                cargo.setItem(1, ItemStack.EMPTY);
                cargo.setItem(2, ItemStack.EMPTY);
                cargo.setChanged();
                furnace.setChanged();
                data.remove("MasonRecipe");
                NpcAccounts.worked(npc);
                return;
            }
            if (!(holder.get().value() instanceof StonecutterRecipe recipe)
                    || !recipe.matches(new SingleRecipeInput(cargo.getItem(1)), level)) {
                data.remove("MasonRecipe");
                return;
            }
            if (!WorkerLogistics.approach(npc, station(npc), 2.5)) return;
            var result =
                    recipe.assemble(
                            new SingleRecipeInput(cargo.getItem(1)), level.registryAccess());
            var pack = InventoryTransactions.copy(cargo, 9);
            pack.set(1, ItemStack.EMPTY);
            if (result.isEmpty() || !InventoryTransactions.add(pack, result, 1)) return;
            InventoryTransactions.commit(cargo, pack);
            data.remove("MasonRecipe");
            data.putInt("MasonCraftWork", data.getInt("MasonCraftWork") + 1);
            NpcAccounts.worked(npc);
            npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            return;
        }
        if (!furnace.getItem(2).isEmpty()) {
            if (!WorkerLogistics.approach(npc, furnacePos, 3)) return;
            var pack = InventoryTransactions.copy(cargo, 9);
            var result = furnace.getItem(2).copy();
            if (!InventoryTransactions.add(pack, result, 1)) return;
            furnace.setItem(2, ItemStack.EMPTY);
            furnace.setChanged();
            InventoryTransactions.commit(cargo, pack);
            data.putInt("MasonCraftWork", data.getInt("MasonCraftWork") + result.getCount());
            NpcAccounts.worked(npc);
            return;
        }
        var choice = Masonry.choose(level, stock, data.getLong("WorkerVillage"));
        if (choice == null) {
            var missing = Masonry.missing(level, stock, data.getLong("WorkerVillage"));
            for (var need : missing.entrySet())
                WorkerRequests.need(npc, need.getKey(), Math.max(1, Math.min(64, need.getValue())));
            data.putString(
                    "GatherStatus", missing.isEmpty() ? "masonry_idle" : "masonry_materials");
            return;
        }
        if (choice.smelt() && !furnace.getItem(0).isEmpty()) return;
        if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
        if (!choice.matrix().isEmpty()) {
            var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
            var pack = InventoryTransactions.copy(cargo, 9);
            for (var cell : choice.matrix()) {
                if (cell.isEmpty()) continue;
                int slot = -1;
                for (int i = 0; i < supplies.size(); i++)
                    if (!supplies.get(i).isEmpty()
                            && ItemStack.isSameItemSameComponents(supplies.get(i), cell)) {
                        slot = i;
                        break;
                    }
                if (slot < 0) return;
                if (!InventoryTransactions.add(pack, cell, 1)
                        && !InventoryTransactions.add(pack, cell, 0)) {
                    WorkerLogistics.pause(npc, "stockroom_full");
                    return;
                }
                supplies.get(slot).shrink(1);
            }
            var matrix = NonNullList.withSize(choice.matrix().size(), ItemStack.EMPTY);
            for (int i = 0; i < matrix.size(); i++) matrix.set(i, choice.matrix().get(i).copy());
            var saved = new CompoundTag();
            net.minecraft.world.ContainerHelper.saveAllItems(saved, matrix, level.registryAccess());
            InventoryTransactions.commit(stock, supplies);
            InventoryTransactions.commit(cargo, pack);
            data.put("MasonMatrix", saved);
            data.putInt("MasonWidth", choice.width());
            data.putInt("MasonHeight", choice.height());
            data.putBoolean("MasonCraft", true);
            data.putBoolean("MasonSmelt", false);
            data.putString("MasonRecipe", choice.recipe().toString());
            return;
        }
        var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
        var pack = InventoryTransactions.copy(cargo, 9);
        int source = -1;
        for (int i = 0; i < supplies.size(); i++)
            if (ItemStack.isSameItemSameComponents(supplies.get(i), choice.input())) {
                source = i;
                break;
            }
        if (source < 0) return;
        supplies.get(source).shrink(1);
        pack.set(1, choice.input().copy());
        if (choice.smelt()
                && !level.getBlockState(furnacePos).getValue(AbstractFurnaceBlock.LIT)
                && furnace.getItem(1).isEmpty()) {
            int fuel = -1;
            for (int i = 0; i < supplies.size(); i++)
                if (supplies.get(i).is(net.minecraft.tags.ItemTags.COALS)) {
                    fuel = i;
                    break;
                }
            if (fuel < 0) {
                WorkerRequests.need(npc, Items.COAL, 8);
                WorkerLogistics.pause(npc, "fuel");
                return;
            }
            pack.set(2, supplies.get(fuel).copyWithCount(1));
            supplies.get(fuel).shrink(1);
            WorkerRequests.supplied(npc, Items.COAL);
        }
        InventoryTransactions.commit(stock, supplies);
        InventoryTransactions.commit(cargo, pack);
        data.putString("MasonRecipe", choice.recipe().toString());
        data.putBoolean("MasonCraft", false);
        data.putBoolean("MasonSmelt", choice.smelt());
        data.putString("GatherStatus", "masonry");
    }
}
