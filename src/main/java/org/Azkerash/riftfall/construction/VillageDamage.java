package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.justice.JailService;

import java.util.*;

/** Preserve actual pre-explosion public works; container contents are never copied into repairs. */
@EventBusSubscriber(modid = "riftfall")
public final class VillageDamage {
    private static final Map<CompoundTag, StructureTemplate> INLINE =
            Collections.synchronizedMap(new WeakHashMap<>());

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void ignition(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled()
                || event.getEntity().level().isClientSide
                || !(event.getTarget() instanceof Creeper creeper)) {
            return;
        }
        var stack = event.getEntity().getItemInHand(event.getHand());
        if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
            creeper.getPersistentData().putUUID("VillageIgniter", event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void pursuit(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Creeper creeper
                && !creeper.level().isClientSide
                && creeper.tickCount % 10 == 0
                && creeper.getTarget() instanceof Player player) {
            creeper.getPersistentData().putUUID("VillagePursuer", player.getUUID());
            creeper.getPersistentData().putLong("VillagePursuitAt", creeper.level().getGameTime());
        }
    }

    public static ServerPlayer responsible(
            ServerLevel level, net.minecraft.world.level.Explosion explosion) {
        if (explosion.getIndirectSourceEntity() instanceof ServerPlayer player) {
            return player;
        }
        if (explosion.getDirectSourceEntity() instanceof Creeper creeper) {
            var tag = creeper.getPersistentData();
            if (tag.hasUUID("VillageIgniter")) {
                return level.getServer().getPlayerList().getPlayer(tag.getUUID("VillageIgniter"));
            }
            if (creeper.getTarget() instanceof ServerPlayer target) {
                return target;
            }
            if (tag.hasUUID("VillagePursuer")
                    && level.getGameTime() - tag.getLong("VillagePursuitAt") <= 200) {
                return level.getServer().getPlayerList().getPlayer(tag.getUUID("VillagePursuer"));
            }
        }
        return null;
    }

    static Long managed(ServerLevel level, BlockPos pos) {
        var registry =
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for (var start :
                level.structureManager()
                        .startsForStructure(
                                new net.minecraft.world.level.ChunkPos(pos),
                                s -> {
                                    var id = registry.getKey(s);
                                    return id != null
                                            && id.getNamespace().equals("minecraft")
                                            && id.getPath().startsWith("village_");
                                })) {
            var b = start.getBoundingBox();
            if (pos.getX() >= b.minX()
                    && pos.getX() <= b.maxX()
                    && pos.getZ() >= b.minZ()
                    && pos.getZ() <= b.maxZ()
                    && pos.getY() >= b.minY() - 12
                    && pos.getY() <= b.maxY()) {
                return start.getChunkPos().toLong();
            }
        }
        for (var e : VillageConstructionData.get(level).records().entrySet()) {
            for (String kind : e.getValue().getCompound("Buildings").getAllKeys()) {
                var b = e.getValue().getCompound("Buildings").getCompound(kind);
                if (!b.contains("Template") || b.contains("Inline")) {
                    continue;
                }
                var template =
                        level.getStructureManager()
                                .getOrCreate(
                                        net.minecraft.resources.ResourceLocation.parse(
                                                b.getString("Template")));
                var box =
                        template.getBoundingBox(
                                new StructurePlaceSettings()
                                        .setRotation(Rotation.valueOf(b.getString("Rotation"))),
                                BlockPos.of(b.getLong("Origin")));
                if (new BoundingBox(
                                box.minX(),
                                box.minY() - 8,
                                box.minZ(),
                                box.maxX(),
                                box.maxY(),
                                box.maxZ())
                        .isInside(pos)) {
                    return e.getKey();
                }
            }
        }
        return null;
    }

    public static void remember(ServerLevel level, long village, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.isAir() || state.is(Blocks.BEDROCK) || !state.getFluidState().isEmpty()) {
            return;
        }
        var record = VillageConstructionData.get(level).village(village);
        var damage = record.getCompound("Damage");
        String key = Long.toString(pos.asLong());
        if (damage.contains(key) || damage.size() >= 8192) {
            return;
        }
        var entry = new CompoundTag();
        entry.put("State", NbtUtils.writeBlockState(state));
        entry.putLong("Pos", pos.asLong());
        var hall = record.getCompound("Buildings").getCompound("association");
        if (hall.contains("Template")) {
            var template =
                    level.getStructureManager()
                            .getOrCreate(
                                    net.minecraft.resources.ResourceLocation.parse(
                                            hall.getString("Template")));
            var bounds =
                    template.getBoundingBox(
                            new StructurePlaceSettings()
                                    .setRotation(Rotation.valueOf(hall.getString("Rotation"))),
                            BlockPos.of(hall.getLong("Origin")));
            entry.putBoolean("HallBenefit", bounds.isInside(pos));
        }
        damage.put(key, entry);
        record.put("Damage", damage);
        VillageConstructionData.get(level).setDirty();
    }

    @SubscribeEvent
    public static void explosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !event.getExplosion().interactsWithBlocks()) {
            return;
        }
        var blamed = responsible(level, event.getExplosion());
        var affected = new HashMap<Long, List<BlockPos>>();
        for (var pos : event.getAffectedBlocks()) {
            Long town = managed(level, pos);
            if (town != null && !level.getBlockState(pos).isAir()) {
                remember(level, town, pos);
                affected.computeIfAbsent(town, k -> new ArrayList<>()).add(pos.immutable());
            }
        }
        if (blamed != null && !blamed.isCreative() && !blamed.isSpectator()) {
            for (var entries : affected.values()) {
                JailService.report(blamed, level, entries.getFirst());
                AssociationReputation.damage(blamed, 1 + entries.size() / 4);
                for (var guard :
                        level.getEntitiesOfClass(
                                AssociationNpc.class,
                                blamed.getBoundingBox().inflate(96),
                                AssociationNpc::isGuard)) {
                    if (JailService.wantedBy(guard, blamed)) {
                        guard.setTarget(blamed);
                    }
                }
                blamed.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable(
                                "message.riftfall.village_damage", entries.size()));
            }
        }
    }

    static boolean plan(Mob npc) {
        var r = ArchitectProjects.record(npc);
        var damage = r.getCompound("Damage");
        if (damage.isEmpty()) {
            return false;
        }
        int x = Integer.MAX_VALUE, y = x, z = x;
        var selected = new ArrayList<CompoundTag>();
        var reserved = new HashSet<String>();
        var root =
                VillageConstructionData.get((ServerLevel) npc.level())
                        .village(npc.getPersistentData().getLong("BuilderVillage"));
        for (var site : ConstructionSites.records(root))
            for (var key : site.getCompound("Project").getList("DamageKeys", Tag.TAG_STRING))
                reserved.add(key.getAsString());
        for (String key : new ArrayList<>(damage.getAllKeys())) {
            if (reserved.contains(key)) continue;
            var entry = damage.getCompound(key);
            var pos = BlockPos.of(entry.getLong("Pos"));
            if (Demolition.pending(
                    (ServerLevel) npc.level(),
                    npc.getPersistentData().getLong("BuilderVillage"),
                    pos)) continue;
            if (MeteorRecovery.blocksRepair(
                    (ServerLevel) npc.level(),
                    npc.getPersistentData().getLong("BuilderVillage"),
                    pos)) continue;
            if (!npc.level().hasChunkAt(pos)) {
                continue;
            }
            var target =
                    NbtUtils.readBlockState(
                            npc.registryAccess()
                                    .lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK),
                            entry.getCompound("State"));
            if (ConstructionMaterials.matches(npc.level().getBlockState(pos), target)) {
                damage.remove(key);
                continue;
            }
            selected.add(entry);
            x = Math.min(x, pos.getX());
            y = Math.min(y, pos.getY());
            z = Math.min(z, pos.getZ());
            if (selected.size() == 512) {
                break;
            }
        }
        if (selected.isEmpty()) {
            ArchitectProjects.dirty(npc);
            return false;
        }
        var origin = new BlockPos(x, y, z);
        var palette = new ListTag();
        var blocks = new ListTag();
        var states = new ArrayList<CompoundTag>();
        var keys = new ListTag();
        int sx = 1, sy = 1, sz = 1;
        for (var entry : selected) {
            var pos = BlockPos.of(entry.getLong("Pos")).subtract(origin);
            var state = entry.getCompound("State");
            int index = states.indexOf(state);
            if (index < 0) {
                index = states.size();
                states.add(state);
                palette.add(state.copy());
            }
            var b = new CompoundTag();
            b.putInt("state", index);
            b.put("pos", ints(pos.getX(), pos.getY(), pos.getZ()));
            blocks.add(b);
            keys.add(StringTag.valueOf(Long.toString(entry.getLong("Pos"))));
            sx = Math.max(sx, pos.getX() + 1);
            sy = Math.max(sy, pos.getY() + 1);
            sz = Math.max(sz, pos.getZ() + 1);
        }
        var inline = new CompoundTag();
        inline.put("palette", palette);
        inline.put("blocks", blocks);
        inline.put("size", ints(sx, sy, sz));
        inline.put("entities", new ListTag());
        var p =
                ArchitectProjects.descriptor(
                        net.minecraft.resources.ResourceLocation.parse("riftfall:village_repairs"),
                        "village_repairs",
                        origin,
                        Rotation.NONE);
        p.put("Inline", inline);
        p.putBoolean("HallBenefit", selected.stream().anyMatch(e -> e.getBoolean("HallBenefit")));
        p.put("DamageKeys", keys);
        p.putBoolean("Renovation", true);
        p.putInt("Cursor", 0);
        r.put("Project", p);
        ArchitectProjects.dirty(npc);
        return true;
    }

    static ListTag ints(int... values) {
        var list = new ListTag();
        for (int value : values) {
            list.add(IntTag.valueOf(value));
        }
        return list;
    }

    static StructureTemplate inline(Mob npc, CompoundTag tag) {
        return INLINE.computeIfAbsent(
                tag,
                key -> {
                    var t = new StructureTemplate();
                    t.load(
                            npc.registryAccess()
                                    .lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK),
                            key);
                    return t;
                });
    }

    static void finished(Mob npc, CompoundTag project) {
        var damage = ArchitectProjects.record(npc).getCompound("Damage");
        for (var tag : project.getList("DamageKeys", Tag.TAG_STRING)) {
            String key = tag.getAsString();
            var entry = damage.getCompound(key);
            if (entry.isEmpty()) {
                continue;
            }
            var pos = BlockPos.of(entry.getLong("Pos"));
            var state =
                    NbtUtils.readBlockState(
                            npc.registryAccess()
                                    .lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK),
                            entry.getCompound("State"));
            if (ConstructionMaterials.matches(npc.level().getBlockState(pos), state)) {
                damage.remove(key);
            }
        }
        ArchitectProjects.dirty(npc);
    }

    private VillageDamage() {}
}
