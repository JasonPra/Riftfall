package org.Azkerash.riftfall.gathering;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Removing a workplace also releases its remote chunk-loading annex. */
final class WorkerWorkbench extends Block {
    private final String annex;

    WorkerWorkbench(Properties properties) {
        this(properties, "forestry");
    }

    WorkerWorkbench(Properties properties, String annex) {
        super(properties);
        this.annex = annex;
    }

    @Override
    protected void onRemove(
            BlockState old, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (old.getBlock() != next.getBlock() && level instanceof ServerLevel server) {
            var data = Worksites.get(server);
            var site = data.site(pos);
            if (site.contains("Village"))
                org.Azkerash.riftfall
                        .territory
                        .SettlementRegions
                        .get(server)
                        .removeAnnex(
                                org.Azkerash.riftfall.territory.SettlementRegions.village(
                                        site.getLong("Village")),
                                annex + ":" + pos.asLong());
            data.remove(pos);
        }
        super.onRemove(old, level, pos, next, moving);
    }
}
