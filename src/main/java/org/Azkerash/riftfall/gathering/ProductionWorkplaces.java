package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.*;

/** A POI recruits a worker; a completed, intact designated workplace permits production. */
public final class ProductionWorkplaces {
    public static StockChest stock(VillageResident npc, BlockPos station, String kind) {
        var level = (ServerLevel) npc.level();
        var data = VillageConstructionData.get(level);
        for (var entry : data.records().entrySet()) {
            var descriptor = entry.getValue().getCompound("Buildings").getCompound(kind);
            int[] b = descriptor.getIntArray("Bounds");
            if (b.length != 6
                    || !new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]).isInside(station))
                continue;
            if (!intact(level, descriptor)) return null;
            var chestPos = ArchitectProjects.worldPosition(descriptor, new BlockPos(9, 1, 3));
            if (!(level.getBlockEntity(chestPos) instanceof StockChest chest)
                    || chest.owner() != null && !chest.owner().equals(npc.getUUID())) return null;
            // No opening stock grant: production uses only supplied goods and real harvested drops.
            chest.claim(npc.getUUID());
            npc.getPersistentData().putLong("MerchantStockPos", chestPos.asLong());
            npc.getPersistentData().putBoolean("MerchantStockSeeded", true);
            npc.getPersistentData().putLong("WorkerVillage", entry.getKey());
            if (kind.equals("miners_lodge")) {
                npc.getPersistentData()
                        .putLong(
                                "MineEntrance",
                                ArchitectProjects.worldPosition(descriptor, new BlockPos(6, 1, -2))
                                        .asLong());
                npc.getPersistentData()
                        .putInt(
                                "MineFacing",
                                net.minecraft.world.level.block.Rotation.valueOf(
                                                descriptor.getString("Rotation"))
                                        .rotate(Direction.NORTH)
                                        .get2DDataValue());
                var entrance = BlockPos.of(npc.getPersistentData().getLong("MineEntrance"));
                var direction =
                        Direction.from2DDataValue(npc.getPersistentData().getInt("MineFacing"));
                var end = entrance.relative(direction, MineRoute.LENGTH);
                org.Azkerash.riftfall
                        .territory
                        .SettlementRegions
                        .get(level)
                        .annex(
                                org.Azkerash.riftfall.territory.SettlementRegions.village(
                                        entry.getKey()),
                                "mining:" + station.asLong(),
                                org.Azkerash.riftfall.territory.RegionShape.rectangle(
                                        Math.min(entrance.getX(), end.getX()) - 3,
                                        Math.min(entrance.getZ(), end.getZ()) - 3,
                                        Math.max(entrance.getX(), end.getX()) + 3,
                                        Math.max(entrance.getZ(), end.getZ()) + 3));
            }

            var sites = Worksites.get(level);
            var permit = sites.site(station);
            if (!permit.contains("Village") || permit.getLong("Village") != entry.getKey()) {
                permit.putLong("Village", entry.getKey());
                sites.setDirty();
            }
            return chest;
        }
        var start = ArchitectProjects.start(level, station);
        if (start.isValid()) {
            var requests =
                    data.village(start.getChunkPos().toLong()).getCompound("WorkplaceRequests");
            requests.putBoolean(kind, true);
            data.village(start.getChunkPos().toLong()).put("WorkplaceRequests", requests);
            data.setDirty();
        }
        return null;
    }

    public static boolean intact(ServerLevel level, net.minecraft.nbt.CompoundTag descriptor) {
        var id =
                net.minecraft.resources.ResourceLocation.tryParse(descriptor.getString("Template"));
        if (id == null) return false;
        var template = level.getStructureManager().get(id);
        if (template.isEmpty()) return false;
        for (var info : ArchitectProjects.blueprint(template.get())) {
            var block = info.state().getBlock();
            if (info.state().isAir()
                    || info.state().is(net.minecraft.world.level.block.Blocks.JIGSAW)
                    || block instanceof net.minecraft.world.level.block.LanternBlock
                    || block instanceof net.minecraft.world.level.block.FlowerPotBlock
                    || block instanceof net.minecraft.world.level.block.SignBlock) continue;
            var p = ArchitectProjects.worldPosition(descriptor, info.pos());
            if (!level.hasChunkAt(p)
                    || level.getBlockState(p).getBlock() != info.state().getBlock()) return false;
        }
        return true;
    }

    private ProductionWorkplaces() {}
}
