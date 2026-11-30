package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.inventory.InventoryTransactions;
import org.Azkerash.riftfall.mixin.VillagePoolElementAccess;

/** A real fishing cottage and its existing accessible chest, rather than buried storage. */
public final class FishingWorkplace {
    static BoundingBox bounds(VillageResident npc) {
        if (npc.getVillagerData().getProfession() != VillagerProfession.FISHERMAN
                || !(npc.level() instanceof ServerLevel level)) return null;
        var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty()
                || job.get().dimension() != level.dimension()
                || !level.getBlockState(job.get().pos()).is(Blocks.BARREL)) return null;
        var station = job.get().pos();
        for (var town : VillageConstructionData.get(level).records().values())
            for (String key : town.getCompound("Buildings").getAllKeys()) {
                var b = town.getCompound("Buildings").getCompound(key);
                int[] box = b.getIntArray("Bounds");
                if (b.getString("Template").contains("fisher") && box.length == 6) {
                    var bounds = new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]);
                    if (bounds.isInside(station)) return bounds;
                }
            }
        var village = ArchitectProjects.start(level, station);
        if (village.isValid())
            for (var piece : village.getPieces())
                if (piece instanceof PoolElementStructurePiece pool
                        && pool.getBoundingBox().isInside(station)
                        && pool.getElement() instanceof SinglePoolElement single) {
                    var id = ((VillagePoolElementAccess) single).riftfall$template().left();
                    if (id.isPresent() && id.get().getPath().contains("fisher"))
                        return pool.getBoundingBox();
                }
        return null;
    }

    public static StockChest claimChest(VillageResident npc) {
        var bounds = bounds(npc);
        if (bounds == null) return null;
        var level = (ServerLevel) npc.level();
        for (var p :
                BlockPos.betweenClosed(
                        bounds.minX(),
                        bounds.minY(),
                        bounds.minZ(),
                        bounds.maxX(),
                        bounds.maxY(),
                        bounds.maxZ())) {
            if (!level.hasChunkAt(p)) continue;
            if (level.getBlockEntity(p) instanceof StockChest stock
                    && (stock.owner() == null || stock.owner().equals(npc.getUUID()))) {
                npc.getPersistentData().putBoolean("MerchantStockSeeded", true);
                ResidentStock.assign(npc, stock);
                return stock;
            }
            if (!(level.getBlockEntity(p) instanceof ChestBlockEntity old)
                    || Worksites.playerPlaced(level, p)) continue;
            // Read the existing chest once (including its legitimate loot), then replace it empty.
            var items = InventoryTransactions.copy(old, old.getContainerSize());
            old.clearContent();
            level.setBlock(p, VillageEconomy.STOCK.get().defaultBlockState(), 3);
            if (!(level.getBlockEntity(p) instanceof StockChest stock))
                throw new IllegalStateException("Fishing chest conversion did not create storage");
            for (int i = 0; i < items.size(); i++) stock.setItem(i, items.get(i));
            stock.setChanged();
            npc.getPersistentData().putBoolean("MerchantStockSeeded", true);
            ResidentStock.assign(npc, stock);
            return stock;
        }
        return null;
    }

    private FishingWorkplace() {}
}
