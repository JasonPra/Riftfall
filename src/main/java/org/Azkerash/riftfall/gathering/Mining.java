package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.NpcAccounts;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

/**
 * A validated, reachable block is harvested once into finite cargo, using its actual loot table.
 */
final class Mining {
    static boolean natural(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE);
    }

    static boolean safe(ServerLevel level, BlockPos p) {
        if (!level.hasChunkAt(p)
                || Worksites.protectedBlock(level, p)
                || level.getBlockEntity(p) != null
                || !natural(level.getBlockState(p))) return false;
        for (var d : Direction.values()) {
            var q = p.relative(d);
            if (!level.hasChunkAt(q) || !level.getFluidState(q).isEmpty()) return false;
        }
        return !(level.getBlockState(p.above()).getBlock() instanceof FallingBlock);
    }

    static boolean harvest(VillageResident npc, BlockPos p, WorkerCargo cargo) {
        return harvestApproved(npc, p, cargo, safe((ServerLevel) npc.level(), p));
    }

    static boolean harvestApproved(
            VillageResident npc, BlockPos p, WorkerCargo cargo, boolean approved) {
        var level = (ServerLevel) npc.level();
        var state = level.getBlockState(p);
        var tool = cargo.getItem(0);
        if (!approved
                || !(tool.getItem() instanceof PickaxeItem)
                || tool.getMaxDamage() - tool.getDamageValue() < 1
                || state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)
                || npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(p)) > 16
                || !WorkerLogistics.visible(npc, p)) return false;
        var pack = InventoryTransactions.copy(cargo, 9);
        for (var drop : Block.getDrops(state, level, p, null, npc, tool))
            if (!InventoryTransactions.add(pack, drop, 1)) return false;
        var equipped = pack.get(0);
        equipped.setDamageValue(equipped.getDamageValue() + 1);
        if (equipped.getDamageValue() >= equipped.getMaxDamage()) pack.set(0, ItemStack.EMPTY);
        if (!level.removeBlock(p, false)) return false;
        InventoryTransactions.commit(cargo, pack);
        npc.swing(InteractionHand.MAIN_HAND);
        NpcAccounts.worked(npc);
        npc.getPersistentData()
                .putInt(
                        "MinedDeliveryWork",
                        npc.getPersistentData().getInt("MinedDeliveryWork") + 1);
        return true;
    }

    private Mining() {}
}
