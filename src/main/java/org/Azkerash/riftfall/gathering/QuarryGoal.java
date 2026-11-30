package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.MasonsQuarry;
import org.Azkerash.riftfall.construction.NpcAccounts;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/**
 * Temporary crew use their own tools/cargo, share the employer's stock, and return gear on layoff.
 */
public final class QuarryGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private int striking;

    public QuarryGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean working(VillageResident npc) {
        return ACTIVE.contains(npc);
    }

    private VillageResident master() {
        var d = npc.getPersistentData();
        return d.hasUUID(QuarryStaff.EMPLOYER)
                        && ((ServerLevel) npc.level()).getEntity(d.getUUID(QuarryStaff.EMPLOYER))
                                instanceof VillageResident n
                        && n.isAlive()
                ? n
                : null;
    }

    private boolean returning() {
        var master = master();
        return npc.getPersistentData().getBoolean(QuarryStaff.RETURN)
                || npc.getVillagerData().getProfession() != VillagerProfession.NONE
                || master == null
                || !MasonryGoal.profession(master);
    }

    private StockChest stock() {
        var master = master();
        if (master != null && MasonryGoal.profession(master)) {
            var s = MasonryGoal.workplace(master);
            if (s != null) {
                npc.getPersistentData().putLong(QuarryStaff.DEPOT, s.getBlockPos().asLong());
                return s;
            }
        }
        var pos = BlockPos.of(npc.getPersistentData().getLong(QuarryStaff.DEPOT));
        return returning()
                        && npc.level().hasChunkAt(pos)
                        && npc.level().getBlockEntity(pos) instanceof StockChest s
                        && (s.owner() == null
                                || s.owner()
                                        .equals(
                                                npc.getPersistentData()
                                                        .getUUID(QuarryStaff.EMPLOYER)))
                ? s
                : null;
    }

    @Override
    public boolean canUse() {
        return QuarryStaff.employed(npc)
                && !npc.isBaby()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && npc.getTradingPlayer() == null
                && !npc.getBrain()
                        .hasMemoryValue(
                                net.minecraft.world.entity.ai.memory.MemoryModuleType.HURT_BY)
                && npc.level().getGameTime() >= npc.getPersistentData().getLong("GatherRetry")
                && (returning() || npc.level().getDayTime() % 24000 < 12000)
                && stock() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.isAlive() && canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
        striking = 0;
    }

    @Override
    public void stop() {
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
    }

    private void paid() {
        int sifted = npc.getPersistentData().getInt("SieveWork");
        if (sifted >= 16) {
            NpcAccounts.contribution(npc, sifted / 16);
            npc.getPersistentData().putInt("SieveWork", sifted % 16);
        }

        int work = npc.getPersistentData().getInt("MinedDeliveryWork");
        if (work >= 16) {
            NpcAccounts.contribution(npc, work / 16);
            npc.getPersistentData().putInt("MinedDeliveryWork", work % 16);
        }
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var stock = stock();
        if (stock == null) return;
        var cargo = new WorkerCargo(npc);
        var d = npc.getPersistentData();
        if (returning()) {
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
            for (int i = 0; i < 9; i++)
                if (!cargo.getItem(i).isEmpty()
                        && !InventoryTransactions.add(supplies, cargo.getItem(i))) {
                    WorkerLogistics.pause(npc, "stockroom_full");
                    return;
                }
            InventoryTransactions.commit(stock, supplies);
            for (int i = 0; i < 9; i++) cargo.setItem(i, ItemStack.EMPTY);
            cargo.setChanged();
            paid();
            d.remove("QuarrySieve");
            d.remove("SieveProgress");
            d.remove(QuarryStaff.EMPLOYER);
            d.remove(QuarryStaff.DEPOT);
            d.remove(QuarryStaff.RETURN);
            d.putLong("QuarryCooldown", npc.level().getGameTime() + 600);
            return;
        }
        var master = master();
        if (master == null) return;
        var b = MasonryGoal.building(master);
        if (b.isEmpty() || !ProductionWorkplaces.intact((ServerLevel) npc.level(), b)) {
            WorkerLogistics.pause(npc, "workplace");
            return;
        }
        if (QuarryStaff.sieving(npc)) {
            MasonProcessing.tick(npc, master, stock, cargo, b);
            return;
        }
        int load = 0;
        for (int i = 1; i < 9; i++) load += cargo.getItem(i).getCount();
        if (load >= 32
                || load > 0
                        && (cargo.getItem(0).isEmpty()
                                || cargo.getItem(0).getMaxDamage()
                                                - cargo.getItem(0).getDamageValue()
                                        < 16)) {
            if (WorkerLogistics.unload(npc, cargo, stock, stock.getBlockPos())) paid();
            return;
        }
        if (!WorkerLogistics.tool(
                npc,
                cargo,
                stock,
                stock.getBlockPos(),
                s -> s.getItem() instanceof PickaxeItem,
                Items.IRON_PICKAXE,
                master)) return;
        if (!QuarryGenerator.prepare(npc, master, stock, cargo, b)) return;
        if (QuarryStaff.stone((ServerLevel) npc.level(), d.getLong("WorkerVillage")) >= 256) {
            d.putString("GatherStatus", "stone_surplus");
            return;
        }
        var output = QuarryGenerator.at(b, MasonsQuarry.OUTPUT);
        if (!npc.level().getBlockState(output).is(Blocks.COBBLESTONE)) {
            d.putString("GatherStatus", "generator_wait");
            return;
        }
        if (!WorkerLogistics.approach(npc, output, 3)) return;
        npc.getLookControl().setLookAt(output.getX() + .5, output.getY() + .5, output.getZ() + .5);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        d.putString("GatherStatus", "quarrying");
        if (++striking < 4) return;
        striking = 0;
        Mining.harvestApproved(
                npc,
                output,
                cargo,
                QuarryGenerator.ready((ServerLevel) npc.level(), b)
                        && ProductionWorkplaces.intact((ServerLevel) npc.level(), b));
    }
}
