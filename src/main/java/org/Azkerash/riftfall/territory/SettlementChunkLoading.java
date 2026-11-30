package org.Azkerash.riftfall.territory;

import net.minecraft.server.level.*;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

/** Our own expiring, force-ticking tickets never touch /forceload or another mod's tickets. */
@EventBusSubscriber(modid = "riftfall")
public final class SettlementChunkLoading {
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create(
                    "riftfall_active_region", Comparator.comparingLong(ChunkPos::toLong), 100);
    private static final Map<ServerLevel, Set<Long>> APPLIED = new WeakHashMap<>();

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        for (var level : event.getServer().getAllLevels()) refresh(level);
    }

    public static void refresh(ServerLevel level) {
        var data = SettlementRegions.get(level);
        data.discover(level);
        var players = new HashSet<Long>();
        for (var player : level.players())
            if (player.isAlive() && !player.isRemoved())
                players.add(player.chunkPosition().toLong());
        var desired = RegionShape.active(data.shapes().values(), players);
        var old = APPLIED.computeIfAbsent(level, l -> new HashSet<>());
        for (long p : new HashSet<>(old))
            if (!desired.contains(p)) {
                var pos = new ChunkPos(p);
                level.getChunkSource().removeRegionTicket(TICKET, pos, 2, pos, true);
                old.remove(p);
            }
        // Refresh expiring tickets while occupied. Force ticking includes crops and saplings.
        for (long p : desired) {
            var pos = new ChunkPos(p);
            level.getChunkSource().addRegionTicket(TICKET, pos, 2, pos, true);
            old.add(p);
        }
    }

    public static Set<Long> active(ServerLevel level) {
        return Set.copyOf(APPLIED.getOrDefault(level, Set.of()));
    }

    public static void release(ServerLevel level) {
        var old = APPLIED.remove(level);
        if (old == null) return;
        for (long p : old) {
            var pos = new ChunkPos(p);
            level.getChunkSource().removeRegionTicket(TICKET, pos, 2, pos, true);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) release(level);
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        for (var level : event.getServer().getAllLevels()) release(level);
    }

    private SettlementChunkLoading() {}
}
