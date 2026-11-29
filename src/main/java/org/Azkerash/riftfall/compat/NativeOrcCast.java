package org.Azkerash.riftfall.compat;

import dev.kubas.playersystem.dungeon.mob.behavior.Telegraph;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Synchronizes stomp poses and interruption with the native damage callback. */
public final class NativeOrcCast {
    public static final String UNTIL = "RiftfallOrcNativeCastUntil";
    public static final String WINDUP = "RiftfallOrcWindupTicks";
    public static final String COMMITTED = "RiftfallOrcStompCommitted";

    private static final String RADIUS = "RiftfallOrcStompRadius";
    private static final String RIPPLE = "RiftfallOrcStompRipple";
    private static final String ORIGIN_X = "RiftfallOrcStompX";
    private static final String ORIGIN_Y = "RiftfallOrcStompY";
    private static final String ORIGIN_Z = "RiftfallOrcStompZ";

    public static boolean casting(Mob mob) {
        return !mob.level().isClientSide && isOrc(mob) && Telegraph.isRunning(mob);
    }

    public static boolean committed(Mob mob) {
        return casting(mob)
                && OrcStompTiming.committed(
                        mob.getPersistentData().getLong(UNTIL), mob.level().getGameTime());
    }

    public static void interrupt(Mob mob) {
        if (casting(mob) && !committed(mob)) {
            // Cancel the actual pending damage callback, not just its presentation.
            Telegraph.cancel(mob);
        }
    }

    @SubscribeEvent
    public static void hurt(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0
                && event.getSource().getEntity() != null
                && event.getEntity() instanceof Mob mob) {
            interrupt(mob);
        }
    }

    @SubscribeEvent
    public static void knockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Mob mob && committed(mob)) {
            event.setCanceled(true);
        }
    }

    public static boolean isOrc(Mob mob) {
        return mob instanceof org.Azkerash.riftfall.OrcEntity
                || BuiltInRegistries.ENTITY_TYPE
                        .getKey(mob.getType())
                        .toString()
                        .equals("player_system:orc_warrior");
    }

    public static boolean active(Mob mob) {
        return mob.isAlive()
                && isOrc(mob)
                && (mob.getPersistentData().getLong(UNTIL) > mob.level().getGameTime()
                        || !mob.level().isClientSide && Telegraph.isRunning(mob));
    }

    public static void begin(Mob mob, int ticks, double radius) {
        if (!mob.isAlive() || !isOrc(mob)) {
            return;
        }
        ticks = Math.clamp(ticks, 1, 12000);
        mob.getPersistentData().putDouble(RADIUS, radius);
        mob.getPersistentData().remove(RIPPLE);
        set(mob, ticks, ticks);
        var patch = EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class);
        if (patch != null) {
            patch.playAnimationSynchronized(OrcWarriorAnimations.SPELL_WINDUP, 0);
        }
    }

    public static void release(Mob mob) {
        if (mob == null || !mob.isAlive() || !isOrc(mob)) {
            return;
        }
        var data = mob.getPersistentData();
        data.putLong(RIPPLE, mob.level().getGameTime());
        data.putDouble(ORIGIN_X, mob.getX());
        data.putDouble(ORIGIN_Y, mob.getY());
        data.putDouble(ORIGIN_Z, mob.getZ());
        set(mob, 16, 0);
        if (mob.level() instanceof ServerLevel level) {
            emitRipple(mob, level);
            level.playSound(
                    null,
                    mob.blockPosition(),
                    net.minecraft.sounds.SoundEvents.IRON_GOLEM_STEP,
                    net.minecraft.sounds.SoundSource.HOSTILE,
                    1.3F,
                    .65F);
        }
        var patch = EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class);
        if (patch != null) {
            patch.playAnimationSynchronized(OrcWarriorAnimations.SPELL_SLAM, 0);
        }
    }

    public static void cancel(Mob mob) {
        if (mob == null || !isOrc(mob) || mob.getPersistentData().getInt(WINDUP) <= 0) {
            return;
        }
        clear(mob);
        set(mob, 0, 0);
        // Never let a late cancellation replace the one-shot death clip with a looping idle.
        if (mob.isAlive()) {
            var patch = EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class);
            if (patch != null && !patch.isStunned()) {
                patch.playAnimationSynchronized(OrcWarriorAnimations.IDLE, 0);
            }
        }
    }

    public static void clear(Mob mob) {
        mob.getPersistentData().remove(UNTIL);
        mob.getPersistentData().remove(WINDUP);
        mob.getPersistentData().remove(COMMITTED);
        mob.getPersistentData().remove(RIPPLE);
    }

    @SubscribeEvent
    public static void commitment(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Mob mob
                && committed(mob)
                && !mob.getPersistentData().getBoolean(COMMITTED)) {
            mob.getPersistentData().putBoolean(COMMITTED, true);
            int remaining =
                    (int)
                            Math.clamp(
                                    mob.getPersistentData().getLong(UNTIL)
                                            - mob.level().getGameTime(),
                                    1,
                                    12000);
            PacketDistributor.sendToPlayersTrackingEntity(
                    mob,
                    new NativeOrcCastPayload(
                            mob.getId(),
                            mob.getUUID(),
                            remaining,
                            mob.getPersistentData().getInt(WINDUP),
                            true));
        }
    }

    @SubscribeEvent
    public static void ripple(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob)
                || !(mob.level() instanceof ServerLevel level)
                || !isOrc(mob)
                || !mob.getPersistentData().contains(RIPPLE)) {
            return;
        }
        emitRipple(mob, level);
    }

    private static void emitRipple(Mob mob, ServerLevel level) {
        var data = mob.getPersistentData();
        long elapsed = level.getGameTime() - data.getLong(RIPPLE);
        if (elapsed < 0 || elapsed >= OrcStompTiming.RIPPLE_TICKS) {
            data.remove(RIPPLE);
            return;
        }
        double radius = OrcStompTiming.rippleRadius(data.getDouble(RADIUS), elapsed);
        double x = data.getDouble(ORIGIN_X),
                y = data.getDouble(ORIGIN_Y),
                z = data.getDouble(ORIGIN_Z);
        int points = Math.max(12, (int) Math.ceil(radius * 16));
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            double px = x + Math.cos(angle) * radius, pz = z + Math.sin(angle) * radius;
            var hit =
                    level.clip(
                            new ClipContext(
                                    new Vec3(px, y + .5, pz),
                                    new Vec3(px, y - 1.5, pz),
                                    ClipContext.Block.COLLIDER,
                                    ClipContext.Fluid.NONE,
                                    mob));
            if (hit.getType() == HitResult.Type.BLOCK) {
                var state = level.getBlockState(hit.getBlockPos());
                level.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, state),
                        px,
                        hit.getLocation().y + .04,
                        pz,
                        1,
                        .025,
                        .025,
                        .025,
                        .025);
            }
        }
    }

    private static void set(Mob mob, int duration, int windup) {
        mob.getPersistentData().putLong(UNTIL, mob.level().getGameTime() + duration);
        mob.getPersistentData().putInt(WINDUP, windup);
        mob.getPersistentData().putBoolean(COMMITTED, false);
        PacketDistributor.sendToPlayersTrackingEntity(
                mob, new NativeOrcCastPayload(mob.getId(), mob.getUUID(), duration, windup, false));
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getTarget() instanceof Mob mob
                && active(mob)) {
            int remaining =
                    (int)
                            Math.clamp(
                                    mob.getPersistentData().getLong(UNTIL)
                                            - mob.level().getGameTime(),
                                    1,
                                    12000);
            PacketDistributor.sendToPlayer(
                    player,
                    new NativeOrcCastPayload(
                            mob.getId(),
                            mob.getUUID(),
                            remaining,
                            mob.getPersistentData().getInt(WINDUP),
                            committed(mob)));
        }
    }

    private NativeOrcCast() {}
}
