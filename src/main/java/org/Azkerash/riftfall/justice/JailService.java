package org.Azkerash.riftfall.justice;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.*;

import org.Azkerash.riftfall.association.AssociationNpc;
import org.Azkerash.riftfall.equipment.player.*;

import java.util.*;

@EventBusSubscriber(modid = "riftfall")
public final class JailService {
    private static final Map<ServerLevel, Set<BlockPos>> JAILS = new WeakHashMap<>();
    private static boolean accelerating;

    public static CompoundTag data(Player player) {
        var root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains("VillageJustice")) {
            persisted.put("VillageJustice", new CompoundTag());
        }
        return persisted.getCompound("VillageJustice");
    }

    public static void register(ServerLevel level, BlockPos pos) {
        JAILS.computeIfAbsent(level, l -> new HashSet<>()).add(pos.immutable());
        JailLocations.get(level).add(pos);
    }

    public static void unregister(ServerLevel level, BlockPos pos) {
        var sites = JAILS.get(level);
        if (sites != null) {
            sites.remove(pos);
        }
    }

    public static boolean inCustody(Player player) {
        return data(player).getBoolean("Custody");
    }

    public static boolean pending(Player player) {
        return data(player).getLong("SurrenderUntil") > player.level().getGameTime();
    }

    private static CompoundTag cases(Player player) {
        var tag = data(player);
        if (!tag.contains("Cases")) {
            var book = new CompoundTag();
            if (tag.getBoolean("ActiveCase")) {
                var legacy = new CompoundTag();
                legacy.putString("Dimension", tag.getString("CaseDimension"));
                legacy.putLong("Position", tag.getLong("CasePos"));
                book.put("legacy", legacy);
            }
            tag.put("Cases", book);
        }
        return tag.getCompound("Cases");
    }

    public static boolean activeCase(Player player) {
        return !cases(player).isEmpty();
    }

    public static void report(Player player, ServerLevel level, BlockPos pos) {
        var tag = data(player);
        var book = cases(player);
        String key = level.dimension().location() + ":" + pos.asLong();
        var charge = new CompoundTag();
        charge.putString("Dimension", level.dimension().location().toString());
        charge.putLong("Position", pos.asLong());
        var jail = nearby(level, pos);
        if (jail != null) {
            charge.putLong("Jail", jail.getBlockPos().asLong());
        }
        book.put(key, charge);
        tag.putBoolean("ActiveCase", true);
        tag.putString("CaseDimension", level.dimension().location().toString());
        tag.putLong("CasePos", pos.asLong());
    }

    public static boolean wantedBy(Entity guard, Player player) {
        if (!activeCase(player)
                || pending(player)
                || inCustody(player)
                || player.isCreative()
                || player.isSpectator()) {
            return false;
        }
        var book = cases(player);
        String dimension = guard.level().dimension().location().toString();
        for (String key : book.getAllKeys()) {
            var charge = book.getCompound(key);
            if (dimension.equals(charge.getString("Dimension"))
                    && guard.blockPosition().distSqr(BlockPos.of(charge.getLong("Position")))
                            < 128 * 128) {
                return true;
            }
        }
        return false;
    }

    public static EvidenceVault nearby(ServerLevel level, BlockPos origin) {
        var known = JailLocations.get(level);
        var candidates = known.positions();
        candidates.addAll(JAILS.getOrDefault(level, Set.of()));
        var loaded =
                candidates.stream()
                        .filter(p -> p.distSqr(origin) < 256 * 256)
                        .sorted(Comparator.comparingDouble(p -> p.distSqr(origin)))
                        .toList();
        for (var pos : loaded) {
            level.getChunkAt(pos);
            if (level.getBlockEntity(pos) instanceof EvidenceVault vault) {
                return vault;
            }
            known.remove(pos);
        }
        // A far annex may never have been loaded yet. Its village start already records its
        // address.
        var registry =
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for (var start :
                level.structureManager()
                        .startsForStructure(
                                new net.minecraft.world.level.ChunkPos(origin),
                                structure -> {
                                    var id = registry.getKey(structure);
                                    return id != null
                                            && id.getNamespace().equals("minecraft")
                                            && id.getPath().startsWith("village_");
                                })) {
            for (var piece : start.getPieces()) {
                if (piece
                                instanceof
                                net.minecraft.world.level.levelgen.structure
                                                        .PoolElementStructurePiece
                                                pool
                        && pool.getElement()
                                instanceof
                                net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement
                                                single
                        && ((org.Azkerash.riftfall.mixin.VillagePoolElementAccess) single)
                                .riftfall$template()
                                .left()
                                .filter(
                                        id ->
                                                id.getNamespace().equals("riftfall")
                                                        && id.getPath().endsWith("/jailhouse"))
                                .isPresent()) {
                    for (var local : List.of(new BlockPos(16, 1, 13), new BlockPos(10, 1, 12))) {
                        var pos =
                                net.minecraft.world.level.levelgen.structure.templatesystem
                                        .StructureTemplate.transform(
                                                local,
                                                net.minecraft.world.level.block.Mirror.NONE,
                                                pool.getRotation(),
                                                BlockPos.ZERO)
                                        .offset(pool.getPosition());
                        if (pos.distSqr(origin) >= 256 * 256) {
                            continue;
                        }
                        level.getChunkAt(pos);
                        if (level.getBlockEntity(pos) instanceof EvidenceVault vault) {
                            register(level, pos);
                            return vault;
                        }
                    }
                }
            }
        }
        return null;
    }

    public static boolean offerSurrender(ServerPlayer player) {
        if (inCustody(player) || pending(player)) {
            return true;
        }
        if (!activeCase(player) || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        var guards =
                player.serverLevel()
                        .getEntitiesOfClass(
                                AssociationNpc.class,
                                player.getBoundingBox().inflate(12),
                                g -> g.isGuard() && g.isAlive() && wantedBy(g, player));
        var golems =
                player.serverLevel()
                        .getEntitiesOfClass(
                                IronGolem.class,
                                player.getBoundingBox().inflate(12),
                                g -> wantedBy(g, player));
        if (guards.isEmpty() && golems.isEmpty()) {
            return false;
        }
        var book = cases(player);
        var selected =
                book.getAllKeys().stream()
                        .map(book::getCompound)
                        .filter(
                                c ->
                                        c.getString("Dimension")
                                                .equals(
                                                        player.level()
                                                                .dimension()
                                                                .location()
                                                                .toString()))
                        .min(
                                Comparator.comparingDouble(
                                        c ->
                                                player.blockPosition()
                                                        .distSqr(
                                                                BlockPos.of(
                                                                        c.getLong("Position")))));
        if (selected.isEmpty()) {
            return false;
        }
        data(player).putString("CaseDimension", selected.get().getString("Dimension"));
        data(player).putLong("CasePos", selected.get().getLong("Position"));
        var vault = nearby(player.serverLevel(), BlockPos.of(data(player).getLong("CasePos")));
        if (vault == null) {
            player.sendSystemMessage(Component.translatable("message.riftfall.no_jail"));
            return true;
        }
        data(player).putLong("SurrenderUntil", player.level().getGameTime() + 400);
        player.getPersistentData().putBoolean(EquipmentState.UTILITY, true);
        EquipmentStatePayload.send(player);
        player.stopUsingItem();
        if (player instanceof EquipmentRefreshAccess access) {
            access.riftfall$refreshEquipment();
        }
        guards.forEach(g -> g.setTarget(null));
        golems.forEach(g -> g.setTarget(null));
        player.openMenu(
                new SimpleMenuProvider(
                        (id, inv, p) -> new SurrenderMenu(id, inv),
                        Component.translatable("gui.riftfall.watch_title", town(vault))));
        return true;
    }

    public static String town(EvidenceVault vault) {
        String[] first = {"Alder", "Stone", "Willow", "Oak", "River", "Ash", "Bright", "Pine"},
                last = {"ford", "haven", "watch", "brook", "field", "stead", "bridge", "wick"};
        int hash = Long.hashCode(vault.local(0, 0).asLong());
        return first[Math.floorMod(hash, first.length)]
                + last[Math.floorMod(hash / 8, last.length)];
    }

    public static void resume(ServerPlayer player) {
        data(player).putLong("SurrenderUntil", 0);
    }

    public static boolean arrest(ServerPlayer player) {
        if (!pending(player) || !activeCase(player) || inCustody(player)) {
            return false;
        }
        var vault = nearby(player.serverLevel(), BlockPos.of(data(player).getLong("CasePos")));
        if (vault == null) {
            return false;
        }
        long now = player.server.overworld().getGameTime();
        int cell = vault.freeCell(now);
        if (cell < 0) {
            player.sendSystemMessage(Component.translatable("message.riftfall.jail_full"));
            return false;
        }
        if (vault.hasEvidence(player)) {
            vault.returnItems(player);
            if (vault.hasEvidence(player)) {
                player.sendSystemMessage(
                        Component.translatable("message.riftfall.evidence_collect_first"));
                return false;
            }
        }
        var tag = data(player);
        long until = now + SentenceRules.ticks(tag.getInt("Convictions"));
        tag.putBoolean("Custody", true);
        tag.putString("JailDimension", player.level().dimension().location().toString());
        tag.putLong("JailPos", vault.getBlockPos().asLong());
        tag.putInt("Cell", cell);
        tag.putLong("Until", until);
        tag.putInt("Convictions", tag.getInt("Convictions") + 1);
        tag.putLong("SurrenderUntil", 0);
        var book = cases(player);
        for (String key : new ArrayList<>(book.getAllKeys())) {
            var charge = book.getCompound(key);
            if (!charge.getString("Dimension")
                    .equals(player.level().dimension().location().toString())) {
                continue;
            }
            if (charge.contains("Jail")
                    ? JailLocations.get((ServerLevel) vault.getLevel())
                            .resolve(BlockPos.of(charge.getLong("Jail")))
                            .equals(vault.getBlockPos())
                    : BlockPos.of(charge.getLong("Position")).distSqr(vault.getBlockPos())
                            < 256 * 256) {
                book.remove(key);
            }
        }
        tag.putBoolean("ActiveCase", !book.isEmpty());
        tag.putLong("SentencedAt", now);
        rememberEffect(player, MobEffects.DIG_SLOWDOWN, "PreviousFatigue");
        rememberEffect(player, MobEffects.WEAKNESS, "PreviousWeakness");
        vault.confiscate(player, cell, until);
        player.getPersistentData().putBoolean(EquipmentState.UTILITY, true);
        EquipmentStatePayload.send(player);
        player.serverLevel()
                .getEntitiesOfClass(
                        Mob.class,
                        player.getBoundingBox().inflate(64),
                        g -> g instanceof IronGolem || g instanceof AssociationNpc)
                .forEach(
                        g -> {
                            if (g.getTarget() == player) {
                                g.setTarget(null);
                            }
                        });
        teleport(player, (ServerLevel) vault.getLevel(), vault.cell(cell));
        player.sendSystemMessage(Component.translatable("message.riftfall.jailed"));
        return true;
    }

    private static void rememberEffect(
            ServerPlayer player, net.minecraft.core.Holder<MobEffect> effect, String key) {
        var current = player.getEffect(effect);
        data(player).remove(key);
        if (current != null) {
            data(player).put(key, current.save());
        }
    }

    private static void restoreEffect(
            ServerPlayer player, net.minecraft.core.Holder<MobEffect> effect, String key) {
        player.removeEffect(effect);
        var tag = data(player);
        if (!tag.contains(key)) {
            return;
        }
        var saved = tag.getCompound(key).copy();
        int duration = saved.getInt("duration");
        long elapsed = player.server.overworld().getGameTime() - tag.getLong("SentencedAt");
        if (duration < 0 || duration > elapsed) {
            if (duration >= 0) {
                saved.putInt("duration", (int) (duration - elapsed));
            }
            var previous = MobEffectInstance.load(saved);
            if (previous != null) {
                player.addEffect(previous);
            }
        }
        tag.remove(key);
    }

    public static long remaining(ServerPlayer player) {
        return Math.max(0, data(player).getLong("Until") - player.server.overworld().getGameTime());
    }

    private static EvidenceVault assigned(ServerPlayer player) {
        var tag = data(player);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("JailDimension"));
        if (id == null) {
            return null;
        }
        var level =
                player.server.getLevel(
                        ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id));
        if (level == null) {
            return null;
        }
        var pos = JailLocations.get(level).resolve(BlockPos.of(tag.getLong("JailPos")));
        tag.putLong("JailPos", pos.asLong());
        level.getChunkAt(pos);
        return level.getBlockEntity(pos) instanceof EvidenceVault vault ? vault : null;
    }

    private static void teleport(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.teleportTo(level, pos.getX() + .5, pos.getY(), pos.getZ() + .5, player.getYRot(), 0);
    }

    public static void rest(ServerPlayer player, BlockPos bunk) {
        if (!inCustody(player)) {
            player.sendSystemMessage(
                    Component.translatable("message.riftfall.bunk_only_prisoners"));
            return;
        }
        var vault = assigned(player);
        if (vault == null
                || player.level() != vault.getLevel()
                || vault.cell(data(player).getInt("Cell")).distSqr(bunk) > 25) {
            return;
        }
        if (!player.server.isSingleplayer()
                || player.server.getPlayerList().getPlayerCount() != 1) {
            player.sendSystemMessage(Component.translatable("message.riftfall.bunk_singleplayer"));
            return;
        }
        data(player).putBoolean("Resting", true);
        var state = player.level().getBlockState(bunk);
        var head =
                state.getValue(net.minecraft.world.level.block.BedBlock.PART)
                                == net.minecraft.world.level.block.state.properties.BedPart.FOOT
                        ? bunk.relative(
                                state.getValue(net.minecraft.world.level.block.BedBlock.FACING))
                        : bunk;
        player.startSleeping(head);
        player.serverLevel().updateSleepingPlayerList();
        player.openMenu(
                new SimpleMenuProvider(
                        (id, inv, p) -> new PrisonRestMenu(id, inv),
                        Component.translatable("gui.riftfall.prison_rest")));
    }

    public static void stopRest(ServerPlayer player) {
        data(player).putBoolean("Resting", false);
        if (player.isSleeping()) {
            player.stopSleeping();
        }
    }

    @SubscribeEvent
    public static void continueRest(CanContinueSleepingEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && inCustody(player)
                && data(player).getBoolean("Resting")
                && player.getSleepingPos()
                        .map(p -> player.level().getBlockState(p).is(JusticeContent.BUNK.get()))
                        .orElse(false)) {
            event.setContinueSleeping(true);
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        if (inCustody(player)) {
            var vault = assigned(player);
            if (vault == null) {
                stopRest(player);
                return;
            }
            if (remaining(player) == 0) {
                var tag = data(player);
                tag.putBoolean("Custody", false);
                tag.putBoolean("Resting", false);
                restoreEffect(player, MobEffects.DIG_SLOWDOWN, "PreviousFatigue");
                restoreEffect(player, MobEffects.WEAKNESS, "PreviousWeakness");
                player.closeContainer();
                teleport(player, (ServerLevel) vault.getLevel(), vault.exit());
                vault.returnItems(player);
                player.sendSystemMessage(Component.translatable("message.riftfall.released"));
                return;
            }
            var cell = vault.cell(data(player).getInt("Cell"));
            if (player.level() != vault.getLevel() || player.blockPosition().distSqr(cell) > 16) {
                teleport(player, (ServerLevel) vault.getLevel(), cell);
            }
            player.addEffect(
                    new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 3, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 4, false, true, true));
            player.displayClientMessage(
                    Component.translatable(
                            "message.riftfall.sentence_remaining", remaining(player) / 20),
                    true);
        } else if (activeCase(player) && !pending(player)) {
            for (var mob :
                    player.serverLevel()
                            .getEntitiesOfClass(
                                    Mob.class,
                                    player.getBoundingBox().inflate(32),
                                    g ->
                                            g instanceof IronGolem
                                                    || g instanceof AssociationNpc npc
                                                            && npc.isGuard())) {
                if (wantedBy(mob, player)) {
                    mob.setTarget(player);
                }
            }
            player.displayClientMessage(
                    Component.translatable(
                            "message.riftfall.surrender_key", Component.keybind("key.swapOffhand")),
                    true);
        }
    }

    @SubscribeEvent
    public static void fastForward(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (accelerating
                || !server.isSingleplayer()
                || server.getPlayerList().getPlayerCount() != 1) {
            return;
        }
        var player = server.getPlayerList().getPlayers().getFirst();
        if (!inCustody(player)
                || !data(player).getBoolean("Resting")
                || !(player.containerMenu instanceof PrisonRestMenu)) {
            return;
        }
        accelerating = true;
        long started = System.nanoTime();
        try {
            for (int i = 0;
                    i < 19
                            && server.getPlayerList().getPlayerCount() == 1
                            && remaining(player) > 0
                            && data(player).getBoolean("Resting")
                            && System.nanoTime() - started < 20_000_000L;
                    i++) {
                server.tickServer(() -> true);
            }
        } finally {
            accelerating = false;
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var old = event.getOriginal().getPersistentData();
        if (old.contains(Player.PERSISTED_NBT_TAG)) {
            event.getEntity()
                    .getPersistentData()
                    .put(
                            Player.PERSISTED_NBT_TAG,
                            old.getCompound(Player.PERSISTED_NBT_TAG).copy());
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopRest(player);
            if (player.server.getPlayerList().getPlayerCount() > 1) {
                for (var prisoner : player.server.getPlayerList().getPlayers()) {
                    if (data(prisoner).getBoolean("Resting")) {
                        stopRest(prisoner);
                        prisoner.closeContainer();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void protect(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && pending(attacker)
                && event.getEntity() != attacker) {
            resume(attacker);
            attacker.closeContainer();
        }
        if (event.getEntity() instanceof ServerPlayer player
                && (pending(player) || inCustody(player))
                && (event.getSource().getEntity() instanceof AssociationNpc
                        || event.getSource().getEntity() instanceof IronGolem)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void resist(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && pending(player)) {
            resume(player);
            player.closeContainer();
        }
    }

    private JailService() {}
}
