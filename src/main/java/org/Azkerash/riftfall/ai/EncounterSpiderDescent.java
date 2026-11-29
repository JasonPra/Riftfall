package org.Azkerash.riftfall.ai;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.EnumSet;

/** Vanilla encounter spiders commit to dropping out of melee-inaccessible wall corners. */
@EventBusSubscriber(modid = "riftfall")
public final class EncounterSpiderDescent extends Goal {
    private final Spider spider;
    private LivingEntity target;
    private int ticks;

    public EncounterSpiderDescent(Spider spider) {
        this.spider = spider;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide()
                && e.getEntity() instanceof Spider s
                && (s.getType() == EntityType.SPIDER || s.getType() == EntityType.CAVE_SPIDER)
                && s.goalSelector.getAvailableGoals().stream()
                        .noneMatch(g -> g.getGoal() instanceof EncounterSpiderDescent))
            { s.goalSelector.addGoal(0, new EncounterSpiderDescent(s)); }
    }

    public static boolean encounter(Spider spider) {
        var data = spider.getPersistentData();
        var dimension = spider.level().dimension().location();
        return data.contains("quintessence_rift")
                || data.contains("player_system_instance")
                || spider.getTags().contains("player_system.dungeon_mob")
                || dimension.getNamespace().equals("player_system")
                        && dimension.getPath().startsWith("dungeon_");
    }

    private boolean valid(LivingEntity candidate) {
        return candidate != null
                && candidate.isAlive()
                && candidate.level() == spider.level()
                && (!(candidate instanceof Player p) || !p.isCreative() && !p.isSpectator())
                && spider.getY() - candidate.getY() > 2.5
                && spider.distanceToSqr(candidate) <= 24 * 24
                && spider.hasLineOfSight(candidate);
    }

    @Override
    public boolean canUse() {
        if (!encounter(spider)
                || !spider.isAlive()
                || spider.isNoAi()
                || spider.isPassenger()
                || spider.isInWaterOrBubble()
                || spider.isInLava()) { return false; }
        if (!spider.horizontalCollision
                && !spider.onClimbable()
                && spider.level().noCollision(spider, spider.getBoundingBox().move(0, .3, 0))
                && spider.level().noCollision(spider, spider.getBoundingBox().inflate(.12, 0, .12)))
            { return false; }
        target = spider.getTarget();
        if (!valid(target)) {
            target = null;
            double distance = 24 * 24;
            for (var player : spider.level().players())
                { if (valid(player) && spider.distanceToSqr(player) < distance) {
                    target = player;
                    distance = spider.distanceToSqr(player);
                } }
        }
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return spider.isAlive()
                && (!spider.onGround() || ticks < 12)
                && !spider.isInWaterOrBubble()
                && !spider.isInLava()
                && !spider.isPassenger()
                && ticks < 80
                && target != null
                && target.isAlive()
                && target.level() == spider.level()
                && spider.getY() > target.getY() + .5;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        ((SpiderDescentAccess) spider).riftfall$setDescending(true);
        spider.getNavigation().stop();
        var motion = spider.getDeltaMovement();
        spider.setDeltaMovement(motion.x, Math.min(motion.y, 0), motion.z);
        if (spider.getTarget() == null) { spider.setTarget(target); }
    }

    @Override
    public void tick() {
        ticks++;
        spider.getNavigation().stop();
        // Let gravity and hit knockback work normally; only steer clear of the wall.
        if (spider.hurtTime > 0) { return; }
        var desired =
                new Vec3(target.getX() - spider.getX(), 0, target.getZ() - spider.getZ())
                        .normalize();
        Vec3 best = Vec3.ZERO;
        double score = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            var step = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            if (!spider.level().noCollision(spider, spider.getBoundingBox().move(step.scale(.4))))
                { continue; }
            double value = step.dot(desired);
            if (value > score) {
                score = value;
                best = step;
            }
        }
        var current = spider.getDeltaMovement();
        spider.setDeltaMovement(best.x * .16, current.y, best.z * .16);
    }

    @Override
    public void stop() {
        ((SpiderDescentAccess) spider).riftfall$setDescending(false);
        if (target != null && target.isAlive() && target.level() == spider.level())
            { spider.getNavigation().moveTo(target, 1.0); }
        target = null;
    }
}
