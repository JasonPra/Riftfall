package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.*;

import org.Azkerash.riftfall.association.AssociationNpc;
import org.Azkerash.riftfall.territory.SettlementRegions;

import java.util.*;
import java.util.function.Supplier;

/** Chunk-persisted ground/public-building states, never a copy of block-entity contents. */
@EventBusSubscriber(modid = "riftfall")
public final class VillageSurface {
    public static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "riftfall");
    public static final Supplier<AttachmentType<CompoundTag>> SURFACE =
            TYPES.register(
                    "village_surface",
                    () ->
                            AttachmentType.builder(() -> new CompoundTag())
                                    .serialize(CompoundTag.CODEC)
                                    .build());
    private static final ThreadLocal<Integer> AUTHORIZED = ThreadLocal.withInitial(() -> 0);
    private static final Map<ServerLevel, Index> INDICES = new WeakHashMap<>();
    private static final Map<LevelChunk, Integer> CURSORS = new WeakHashMap<>();
    private static final Map<ServerLevel, Integer> CHUNKS = new WeakHashMap<>();

    private record Index(long at, Map<Long, Long> chunks) {}

    public record Change(
            ServerLevel level,
            LevelChunk chunk,
            long village,
            BlockPos pos,
            BlockState old,
            boolean authorized) {}

    public static <T> T authorized(Supplier<T> operation) {
        int before = AUTHORIZED.get();
        AUTHORIZED.set(before + 1);
        try {
            return operation.get();
        } finally {
            if (before == 0) AUTHORIZED.remove();
            else AUTHORIZED.set(before);
        }
    }

    public static void npcTick(Entity entity, Runnable operation) {
        if (entity instanceof Villager || entity instanceof AssociationNpc)
            authorized(
                    () -> {
                        operation.run();
                        return null;
                    });
        else operation.run();
    }

    private static Map<Long, Long> borders(ServerLevel level) {
        var index = INDICES.get(level);
        if (index == null || level.getGameTime() - index.at() >= 20) {
            var chunks = new LinkedHashMap<Long, Long>();
            for (var e : SettlementRegions.get(level).shapes().entrySet()) {
                if (!e.getKey().startsWith("village:")) continue;
                try {
                    long village = Long.parseLong(e.getKey().substring(8));
                    for (long c : e.getValue().border()) chunks.putIfAbsent(c, village);
                } catch (NumberFormatException ignored) {
                }
            }
            index = new Index(level.getGameTime(), chunks);
            INDICES.put(level, index);
        }
        return index.chunks();
    }

    public static Long village(ServerLevel level, BlockPos pos) {
        if (VillageProperty.playerLand(level, pos)) return null;
        Long id = borders(level).get(new ChunkPos(pos).toLong());
        return id != null ? id : VillageDamage.managed(level, pos);
    }

    private static CompoundTag map(CompoundTag tag, String name) {
        if (!tag.contains(name)) tag.put(name, new CompoundTag());
        return tag.getCompound(name);
    }

    private static String key(BlockPos pos) {
        return Long.toString(pos.asLong());
    }

    private static BlockState read(ServerLevel level, CompoundTag state) {
        return NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), state);
    }

    private static boolean soil(BlockState s) {
        return s.is(BlockTags.DIRT)
                || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(Blocks.DIRT_PATH)
                || s.is(Blocks.FARMLAND)
                || s.is(Blocks.SAND)
                || s.is(Blocks.RED_SAND)
                || s.is(Blocks.GRAVEL)
                || s.is(Blocks.CLAY)
                || s.is(Blocks.MUD)
                || s.is(Blocks.BEDROCK)
                || s.is(Blocks.SNOW_BLOCK)
                || s.is(Blocks.ICE);
    }

    public static CompoundTag snapshot(ServerLevel level, LevelChunk chunk, long village) {
        var tag = chunk.getData(SURFACE.get());
        boolean dirty = !tag.contains("Version");
        var cells = map(tag, "Cells");
        var root = VillageConstructionData.get(level).village(village);
        if (!tag.contains("Version")) {
            tag.putInt("Version", 1);
            tag.putLong("Village", village);
            var cp = chunk.getPos();
            for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
                for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                    int y =
                            chunk.getHeight(
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
                    for (; y >= level.getMinBuildHeight(); y--)
                        if (soil(chunk.getBlockState(new BlockPos(x, y, z)))) break;
                    for (int depth = 0;
                            depth < 8 && y - depth >= level.getMinBuildHeight();
                            depth++) {
                        var p = new BlockPos(x, y - depth, z);
                        cells.put(key(p), NbtUtils.writeBlockState(chunk.getBlockState(p)));
                    }
                }
        }
        // Capture real native-house/stockroom states, including intentional empty spaces. No BE
        // NBT.
        var seen = map(tag, "Buildings");
        for (String id : root.getCompound("Buildings").getAllKeys()) {
            var b = root.getCompound("Buildings").getCompound(id);
            int[] a = b.getIntArray("Bounds");
            if (a.length != 6) continue;
            String identity = id + ":" + b.getLong("Origin");
            if (seen.contains(identity)) continue;
            var cp = chunk.getPos();
            int x0 = Math.max(a[0], cp.getMinBlockX()),
                    x1 = Math.min(a[3], cp.getMaxBlockX()),
                    z0 = Math.max(a[2], cp.getMinBlockZ()),
                    z1 = Math.min(a[5], cp.getMaxBlockZ());
            if (x0 > x1 || z0 > z1) continue;
            for (var p :
                    BlockPos.betweenClosed(
                            x0,
                            Math.max(a[1], level.getMinBuildHeight()),
                            z0,
                            x1,
                            Math.min(a[4], level.getMaxBuildHeight() - 1),
                            z1))
                cells.put(key(p), NbtUtils.writeBlockState(chunk.getBlockState(p)));
            seen.putBoolean(identity, true);
            dirty = true;
        }
        // An existing damage record always outranks a late snapshot of an already damaged parcel.
        for (String id : root.getCompound("Damage").getAllKeys()) {
            var d = root.getCompound("Damage").getCompound(id);
            var p = BlockPos.of(d.getLong("Pos"));
            if (new ChunkPos(p).equals(chunk.getPos())
                    && !cells.getCompound(id).equals(d.getCompound("State"))) {
                cells.put(id, d.getCompound("State").copy());
                dirty = true;
            }
        }
        if (dirty) chunk.setUnsaved(true);
        return tag;
    }

    public static Change before(ServerLevel level, BlockPos pos) {
        if (!level.getServer().isSameThread()) return null;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return null;
        Long village = village(level, pos);
        if (village == null) return null;
        snapshot(level, chunk, village);
        return new Change(
                level,
                chunk,
                village,
                pos.immutable(),
                chunk.getBlockState(pos),
                AUTHORIZED.get() > 0);
    }

    private static boolean ecology(BlockState old, BlockState now) {
        return old.getBlock() == now.getBlock()
                || (old.is(BlockTags.DIRT) && now.is(BlockTags.DIRT));
    }

    private static boolean matches(BlockState actual, BlockState target) {
        if (target.is(Blocks.DIRT_PATH) || target.is(Blocks.FARMLAND))
            return actual.getBlock() == target.getBlock();
        return ConstructionMaterials.matches(actual, target) || ecology(target, actual);
    }

    public static void changed(Change c) {
        if (c == null) return;
        var level = c.level();
        var pos = c.pos();
        var now = level.getBlockState(pos);
        if (now == c.old()) return;
        var tag = c.chunk().getData(SURFACE.get());
        var cells = map(tag, "Cells");
        String id = key(pos);
        var stations = map(tag, "Stations");
        if (c.authorized()) {
            if (MeteorRecovery.preservesGround(level, c.village(), pos, now)) return;
            commit(c.chunk(), tag, pos, now);
            if (stations.contains(id) && !workstation(level, now) && !now.isAir())
                stations.remove(id);
            return;
        }
        // A player may remove their exempt recruitment station without resurrecting it forever.
        if (stations.contains(id) && workstation(level, c.old()) && now.isAir()) {
            commit(c.chunk(), tag, pos, now);
            return;
        }
        if (!cells.contains(id)) return;
        var target = read(level, cells.getCompound(id));
        if (!matches(now, target)) expect(level, c.village(), pos, target);
    }

    private static void commit(LevelChunk chunk, CompoundTag tag, BlockPos pos, BlockState state) {
        map(tag, "Cells").put(key(pos), NbtUtils.writeBlockState(state));
        chunk.setUnsaved(true);
        var level = (ServerLevel) chunk.getLevel();
        var root = VillageConstructionData.get(level).village(tag.getLong("Village"));
        root.getCompound("Damage").remove(key(pos));
        VillageConstructionData.get(level).setDirty();
    }

    /** Explicitly adopt a retired/cleared public parcel even where no block mutation was needed. */
    public static void adopt(ServerLevel level, BlockPos pos) {
        var change = before(level, pos);
        if (change != null)
            commit(
                    change.chunk(),
                    change.chunk().getData(SURFACE.get()),
                    pos,
                    level.getBlockState(pos));
    }

    public static void expect(ServerLevel level, long village, BlockPos pos, BlockState state) {
        if (VillageProperty.playerLand(level, pos)) return;
        var root = VillageConstructionData.get(level).village(village);
        var damage = map(root, "Damage");
        if (damage.contains(key(pos)) || damage.size() >= 8192) return;
        var d = new CompoundTag();
        d.putLong("Pos", pos.asLong());
        d.put("State", NbtUtils.writeBlockState(state));
        damage.put(key(pos), d);
        VillageConstructionData.get(level).setDirty();
    }

    public static boolean workstation(ServerLevel level, BlockState state) {
        return PoiTypes.forState(state)
                .map(
                        poi ->
                                level
                                        .registryAccess()
                                        .registryOrThrow(Registries.VILLAGER_PROFESSION)
                                        .stream()
                                        .anyMatch(
                                                job ->
                                                        job.heldJobSite().test(poi)
                                                                || job.acquirableJobSite()
                                                                        .test(poi)))
                .orElse(false);
    }

    public static boolean stationOverride(ServerLevel level, BlockPos pos) {
        var c = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (c == null || !c.hasData(SURFACE.get())) return false;
        var tag = c.getData(SURFACE.get());
        return tag.getCompound("Stations").contains(key(pos))
                && matches(
                        level.getBlockState(pos),
                        read(level, tag.getCompound("Cells").getCompound(key(pos))));
    }

    public static boolean obsoleteRepair(ServerLevel level, BlockPos pos, BlockState target) {
        if (VillageProperty.playerLand(level, pos)) return true;
        var c = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (c == null || !c.hasData(SURFACE.get())) return false;
        var cells = c.getData(SURFACE.get()).getCompound("Cells");
        return cells.contains(key(pos))
                && !matches(target, read(level, cells.getCompound(key(pos))));
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled()
                || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof ServerPlayer player)) return;
        var snaps =
                event instanceof BlockEvent.EntityMultiPlaceEvent multi
                        ? multi.getReplacedBlockSnapshots()
                        : List.of(event.getBlockSnapshot());
        var fined = new HashSet<Long>();
        for (var snap : snaps) {
            var p = snap.getPos();
            Long town = village(level, p);
            if (town == null) continue;
            var c = level.getChunkAt(p);
            var tag = snapshot(level, c, town);
            var now = level.getBlockState(p);
            if (workstation(level, now)) {
                map(tag, "Stations").putBoolean(key(p), true);
                commit(c, tag, p, now);
                continue;
            }
            var cells = map(tag, "Cells");
            if (!cells.contains(key(p)))
                cells.put(key(p), NbtUtils.writeBlockState(snap.getState()));
            expect(level, town, p, read(level, cells.getCompound(key(p))));
            c.setUnsaved(true);
            fined.add(town);
        }
        for (long town : fined) PublicWorksFines.issue(player, town);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        for (var level : event.getServer().getAllLevels()) {
            var border = borders(level);
            if (border.isEmpty()) continue;
            var positions = new ArrayList<>(border.keySet());
            int cursor = Math.floorMod(CHUNKS.getOrDefault(level, 0), positions.size());
            CHUNKS.put(level, cursor + 1);
            long id = positions.get(cursor);
            var cp = new ChunkPos(id);
            var chunk = level.getChunkSource().getChunkNow(cp.x, cp.z);
            if (chunk == null) continue;
            var tag = snapshot(level, chunk, border.get(id));
            var cells = tag.getCompound("Cells");
            var keys = new ArrayList<>(cells.getAllKeys());
            if (keys.isEmpty()) continue;
            int offset = Math.floorMod(CURSORS.getOrDefault(chunk, 0), keys.size());
            for (int i = 0; i < Math.min(128, keys.size()); i++) {
                String key = keys.get((offset + i) % keys.size());
                var p = BlockPos.of(Long.parseLong(key));
                if (VillageProperty.playerLand(level, p)) continue;
                var target = read(level, cells.getCompound(key));
                if (!matches(chunk.getBlockState(p), target))
                    expect(level, border.get(id), p, target);
            }
            CURSORS.put(chunk, offset + 128);
        }
    }

    private VillageSurface() {}
}
