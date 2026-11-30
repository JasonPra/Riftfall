package org.Azkerash.riftfall.gathering;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.MasonsQuarry;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

/** One cobblestone, one gravel and one actual pickaxe use at the workshop's crushing anvil. */
final class MasonCrushing {
    static final int COBBLESTONE_RESERVE = 4 * 64;

    /** Construction stock and promised courier loads are unavailable to optional crushing. */
    static int crushable(VillageResident npc, StockChest stock) {
        return Math.max(
                0,
                FluidCollectionGoal.count(HaulReservations.available(npc, stock), Items.COBBLESTONE)
                        - COBBLESTONE_RESERVE);
    }

    static boolean tick(VillageResident npc, StockChest stock, WorkerCargo cargo, CompoundTag b) {
        var data = npc.getPersistentData();
        boolean active = data.getBoolean("MasonCrushing");
        if (!active) {
            if (data.contains("MasonRecipe")
                    || data.getBoolean("MasonRefuel")
                    || WorkerLogistics.carrying(cargo)) return false;
            var level = (ServerLevel) npc.level();
            boolean need =
                    FluidCollectionGoal.count(stock, Items.GRAVEL) < 32
                            && (MasonProcessing.needsSand(
                                            level, stock, data.getLong("WorkerVillage"))
                                    || Masonry.demands(level, data.getLong("WorkerVillage"))
                                                    .getOrDefault(Items.GRAVEL, 0)
                                            > FluidCollectionGoal.count(stock, Items.GRAVEL));
            if (!need || crushable(npc, stock) == 0) return false;
            boolean available =
                    cargo.getItem(0).getItem() instanceof PickaxeItem
                            && cargo.getItem(0).getMaxDamage() - cargo.getItem(0).getDamageValue()
                                    >= 16;
            for (int i = 0; i < stock.getContainerSize(); i++) {
                var tool = stock.getItem(i);
                available |=
                        tool.getItem() instanceof PickaxeItem
                                && tool.getMaxDamage() - tool.getDamageValue() >= 16;
            }
            if (!available) {
                WorkerRequests.need(npc, Items.IRON_PICKAXE, 1);
                return false;
            }
            if (!WorkerLogistics.tool(
                    npc,
                    cargo,
                    stock,
                    stock.getBlockPos(),
                    s -> s.getItem() instanceof PickaxeItem,
                    Items.IRON_PICKAXE)) return true;
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return true;
            // Walking/tool retrieval may span ticks: recheck promises at the actual withdrawal.
            if (crushable(npc, stock) == 0) return false;
            for (int i = 0; i < stock.getContainerSize(); i++)
                if (stock.getItem(i).is(Items.COBBLESTONE)) {
                    cargo.setItem(1, stock.removeItem(i, 1));
                    cargo.setChanged();
                    stock.setChanged();
                    data.putBoolean("MasonCrushing", true);
                    data.putInt("CrushProgress", 0);
                    return true;
                }
            return false;
        }
        if (!cargo.getItem(1).is(Items.COBBLESTONE)
                || !(cargo.getItem(0).getItem() instanceof PickaxeItem)) {
            data.remove("MasonCrushing");
            return false;
        }
        var pos = QuarryGenerator.at(b, MasonsQuarry.CRUSHER);
        if (!npc.level().getBlockState(pos).is(Blocks.ANVIL)) {
            WorkerLogistics.pause(npc, "workplace");
            return true;
        }
        if (!WorkerLogistics.approach(npc, pos, 2.5)) return true;
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        data.putString("GatherStatus", "crushing");
        int progress = data.getInt("CrushProgress") + 10;
        data.putInt("CrushProgress", progress);
        if (progress < 60) return true;
        var pack = InventoryTransactions.copy(cargo, 9);
        pack.get(1).shrink(1);
        if (!InventoryTransactions.add(pack, new ItemStack(Items.GRAVEL), 1)) {
            WorkerLogistics.pause(npc, "cargo_full");
            return true;
        }
        var tool = pack.get(0);
        tool.setDamageValue(tool.getDamageValue() + 1);
        if (tool.getDamageValue() >= tool.getMaxDamage()) pack.set(0, ItemStack.EMPTY);
        InventoryTransactions.commit(cargo, pack);
        data.remove("MasonCrushing");
        data.remove("CrushProgress");
        data.putInt("MasonCraftWork", data.getInt("MasonCraftWork") + 1);
        org.Azkerash.riftfall.construction.NpcAccounts.worked(npc);
        return true;
    }

    private MasonCrushing() {}
}
