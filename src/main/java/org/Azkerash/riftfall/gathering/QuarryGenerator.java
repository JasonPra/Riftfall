package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.MasonsQuarry;
import org.Azkerash.riftfall.construction.ArchitectProjects;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

/** Supplies the basin once; all subsequent cobblestone is produced by vanilla fluid ticks. */
final class QuarryGenerator {
    static BlockPos at(CompoundTag building, BlockPos local) {
        return ArchitectProjects.worldPosition(building, local);
    }

    static boolean ready(ServerLevel level, CompoundTag b) {
        return level.getFluidState(at(b, MasonsQuarry.WATER)).isSourceOfType(Fluids.WATER)
                && level.getFluidState(at(b, MasonsQuarry.LAVA)).isSourceOfType(Fluids.LAVA);
    }

    static boolean prepare(
            VillageResident npc,
            VillageResident master,
            StockChest stock,
            WorkerCargo cargo,
            CompoundTag building) {
        var level = (ServerLevel) npc.level();
        if (ready(level, building)) {
            WorkerRequests.supplied(master, Items.WATER_BUCKET);
            WorkerRequests.supplied(master, Items.LAVA_BUCKET);
            return true;
        }
        var owner = master.getPersistentData();
        if (owner.hasUUID("QuarryPreparer")
                && !owner.getUUID("QuarryPreparer").equals(npc.getUUID())) {
            var other = level.getEntity(owner.getUUID("QuarryPreparer"));
            if (other instanceof VillageResident n
                    && n.isAlive()
                    && QuarryStaff.employed(n)
                    && !QuarryStaff.sieving(n)
                    && n.getPersistentData()
                            .getUUID(QuarryStaff.EMPLOYER)
                            .equals(master.getUUID())) {
                npc.getPersistentData().putString("GatherStatus", "generator_wait");
                return false;
            }
        }
        owner.putUUID("QuarryPreparer", npc.getUUID());
        var pit = at(building, MasonsQuarry.PIT);
        if (!level.getBlockState(pit).isAir()
                && !level.getFluidState(pit).is(net.minecraft.tags.FluidTags.WATER)) {
            if (!Mining.natural(level.getBlockState(pit))
                    || level.getBlockEntity(pit) != null
                    || !level.getBlockState(pit.below())
                            .isFaceSturdy(level, pit.below(), Direction.UP)) {
                WorkerLogistics.pause(npc, "generator_blocked");
                return false;
            }
            if (!WorkerLogistics.approach(npc, pit, 3)) return false;
            Mining.harvestApproved(npc, pit, cargo, true);
            return false;
        }
        if (!source(
                npc,
                master,
                stock,
                cargo,
                at(building, MasonsQuarry.WATER),
                Items.WATER_BUCKET,
                Blocks.WATER)) return false;
        return source(
                npc,
                master,
                stock,
                cargo,
                at(building, MasonsQuarry.LAVA),
                Items.LAVA_BUCKET,
                Blocks.LAVA);
    }

    static boolean source(
            VillageResident npc,
            VillageResident master,
            StockChest stock,
            WorkerCargo cargo,
            BlockPos p,
            Item bucket,
            Block fluid) {
        var expected = bucket == Items.WATER_BUCKET ? Fluids.WATER : Fluids.LAVA;
        if (npc.level().getFluidState(p).isSourceOfType(expected)) return true;
        if (!npc.level().getBlockState(p).canBeReplaced()) {
            WorkerLogistics.pause(npc, "generator_blocked");
            return false;
        }
        int carried = -1;
        for (int i = 1; i < 9; i++)
            if (cargo.getItem(i).is(bucket)) {
                carried = i;
                break;
            }
        if (carried < 0) {
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return false;
            var pack = InventoryTransactions.copy(cargo, 9);
            var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
            int index = -1;
            for (int i = 0; i < supplies.size(); i++)
                if (supplies.get(i).is(bucket)) {
                    index = i;
                    break;
                }
            if (index < 0) {
                WorkerRequests.need(master, bucket, 1);
                WorkerLogistics.pause(npc, "generator_supplies");
                return false;
            }
            if (!InventoryTransactions.add(pack, new ItemStack(bucket), 1)) {
                WorkerLogistics.pause(npc, "stockroom_full");
                return false;
            }
            supplies.get(index).shrink(1);
            InventoryTransactions.commit(stock, supplies);
            InventoryTransactions.commit(cargo, pack);
            WorkerRequests.supplied(master, bucket);
            return false;
        }
        if (!WorkerLogistics.approach(npc, p, 3)) return false;
        var pack = InventoryTransactions.copy(cargo, 9);
        pack.get(carried).shrink(1);
        if (!InventoryTransactions.add(pack, new ItemStack(Items.BUCKET), 1)) return false;
        npc.level().setBlock(p, fluid.defaultBlockState(), 3);
        InventoryTransactions.commit(cargo, pack);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    private QuarryGenerator() {}
}
