package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.Azkerash.riftfall.behavior.skills.*;
import org.Azkerash.riftfall.stamina.MobStamina;

import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.*;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.*;

/** NPC executors for actual Epic Fight loadout skills; blocks and evasions spend shared stamina. */
public final class GuardSkills {
    private static boolean guard(Mob mob) {
        return mob instanceof AssociationNpc n && n.isGuard();
    }

    public static void register() {
        MobSkillLoadout.registerAdapter(
                EpicFightSkills.GUARD.get().getRegistryName(),
                GuardSkills::guard,
                new BlockSkill(false));
        MobSkillLoadout.registerAdapter(
                EpicFightSkills.PARRYING.get().getRegistryName(),
                GuardSkills::guard,
                new BlockSkill(true));
        MobSkillLoadout.registerAdapter(
                EpicFightSkills.STEP.get().getRegistryName(),
                GuardSkills::guard,
                new DodgeSkill(false));
        MobSkillLoadout.registerAdapter(
                EpicFightSkills.ROLL.get().getRegistryName(),
                GuardSkills::guard,
                new DodgeSkill(true));
    }

    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> PARRY_SHIELDS =
            net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM,
                    net.minecraft.resources.ResourceLocation.parse("riftfall:guard_parry_shields"));

    public static boolean canParry(Mob mob) {
        return mob.getOffhandItem().is(PARRY_SHIELDS);
    }

    public static void install(AssociationNpc npc) {
        if (!npc.isGuard()) return;
        var current = MobSkillLoadout.equipped(npc, SkillSlots.GUARD);
        if (current == null
                || current == EpicFightSkills.GUARD.get()
                || current == EpicFightSkills.PARRYING.get()) {
            var desired =
                    canParry(npc) ? EpicFightSkills.PARRYING.get() : EpicFightSkills.GUARD.get();
            if (current != desired) MobSkillLoadout.equip(npc, SkillSlots.GUARD, desired);
        }
        if (npc.getPersistentData().getBoolean("GuardSkillsGranted")) return;
        if (MobSkillLoadout.equipped(npc, SkillSlots.DODGE) == null)
            MobSkillLoadout.equip(
                    npc,
                    SkillSlots.DODGE,
                    npc.role() == AssociationNpc.Role.RANGER
                            ? EpicFightSkills.ROLL.get()
                            : EpicFightSkills.STEP.get());
        if (MobSkillLoadout.equipped(npc, SkillSlots.IDENTITY) == null
                && npc.role() == AssociationNpc.Role.GUARD)
            MobSkillLoadout.equip(
                    npc, SkillSlots.IDENTITY, org.Azkerash.riftfall.RiftfallSkills.BACKSTAB.get());
        npc.getPersistentData().putBoolean("GuardSkillsGranted", true);
    }

    static boolean ready(Mob mob, LivingEntity target) {
        var patch = EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class);
        return guard(mob)
                && mob.isAlive()
                && !mob.isNoAi()
                && target != null
                && target.isAlive()
                && !mob.isAlliedTo(target)
                && !MobStamina.panting(mob)
                && patch != null
                && !patch.isStunned()
                && !patch.getEntityState().inaction()
                && !patch.getEntityState().attacking();
    }

    static boolean threatening(LivingEntity target) {
        var patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        return target.swinging || patch != null && patch.getEntityState().attacking();
    }

    public static boolean blocking(Mob npc) {
        return guard(npc)
                && npc.level().getGameTime() < npc.getPersistentData().getLong("GuardBlockUntil")
                && org.Azkerash.riftfall.shield.ShieldCollisions.isShield(npc.getOffhandItem());
    }

    public static AttackResult defend(
            AssociationCombatPatch patch,
            net.minecraft.world.damagesource.DamageSource source,
            AttackResult hit) {
        var npc = patch.getOriginal();
        long now = npc.level().getGameTime();
        if (hit.resultType != AttackResult.ResultType.SUCCESS
                || hit.damage <= 0
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTypeTags.BYPASSES_SHIELD)) return hit;
        if (now >= npc.getPersistentData().getLong("GuardDodgeFrom")
                && now < npc.getPersistentData().getLong("GuardDodgeUntil"))
            return AttackResult.missed(hit.damage);
        if (!blocking(npc)
                || !org.Azkerash.riftfall.shield.ShieldCollisions.contact(npc, source)
                || source instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource epic
                        && epic.is(
                                yesman.epicfight.world.damagesource.EpicFightDamageTypeTags
                                        .GUARD_PUNCTURE)) return hit;
        boolean parry =
                canParry(npc)
                        && now < npc.getPersistentData().getLong("GuardParryUntil")
                        && source.getDirectEntity() instanceof LivingEntity;
        if (!MobStamina.spend(
                npc, parry ? 2 : 3 + hit.damage * .4, "guard " + (parry ? "parry" : "block")))
            return hit;
        npc.getOffhandItem()
                .hurtAndBreak(Math.max(1, (int) hit.damage / 4), npc, EquipmentSlot.OFFHAND);
        npc.playSound(EpicFightSounds.CLASH.get(), 1, parry ? 1.15f : .95f);
        patch.playAnimationSynchronized(Animations.BIPED_HIT_SHIELD, 0);
        if (source.getEntity() != null) {
            var attacker =
                    EpicFightCapabilities.getEntityPatch(
                            source.getEntity(), LivingEntityPatch.class);
            if (attacker != null) {
                attacker.onAttackBlocked(source, patch);
                if (parry)
                    attacker.applyStun(yesman.epicfight.world.damagesource.StunType.SHORT, .4f);
            }
        }
        if (parry) npc.getPersistentData().putLong("GuardParryUntil", 0);
        return AttackResult.blocked(0);
    }

    private record BlockSkill(boolean parry) implements MobActiveSkill {
        public boolean canUse(Mob mob, LivingEntity target) {
            return ready(mob, target)
                    && (!parry || canParry(mob))
                    && mob.distanceToSqr(target) < 16
                    && org.Azkerash.riftfall.shield.ShieldCollisions.isShield(mob.getOffhandItem())
                    && (threatening(target) || mob.getRandom().nextInt(12) == 0);
        }

        public double staminaCost(Mob mob) {
            return 2;
        }

        public int cooldownTicks() {
            return 70;
        }

        public Execution start(Mob mob, LivingEntity target) {
            long start = mob.level().getGameTime();
            mob.getNavigation().stop();
            mob.setSprinting(false);
            mob.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
            mob.getPersistentData().putLong("GuardBlockUntil", start + 16);
            mob.getPersistentData().putLong("GuardParryUntil", parry ? start + 4 : 0);
            return new Execution() {
                public boolean running() {
                    return mob.isAlive() && mob.hurtTime == 0 && blocking(mob) && target.isAlive();
                }

                public void tick() {
                    mob.getLookControl().setLookAt(target, 60, 60);
                }

                public void stop() {
                    mob.getPersistentData().remove("GuardBlockUntil");
                    mob.getPersistentData().remove("GuardParryUntil");
                    mob.stopUsingItem();
                }
            };
        }
    }

    private record DodgeSkill(boolean roll) implements MobActiveSkill {
        private Vec3 away(Mob mob, LivingEntity target) {
            return mob.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        }

        public boolean canUse(Mob mob, LivingEntity target) {
            if (!ready(mob, target)
                    || !mob.onGround()
                    || mob.isInWaterOrBubble()
                    || mob.distanceToSqr(target) > 20.25
                    || !threatening(target)
                    || mob.level()
                            .getBlockStates(mob.getBoundingBox().deflate(.05))
                            .anyMatch(s -> s.is(Blocks.COBWEB))) return false;
            var direction = away(mob, target);
            if (direction.lengthSqr() < .5) return false;
            for (int i = 1; i <= 6; i++) {
                var shift = direction.scale((roll ? 2.4 : 1.6) * i / 6);
                var floor = BlockPos.containing(mob.position().add(shift).add(0, -.1, 0));
                if (!mob.level().noCollision(mob, mob.getBoundingBox().move(shift))
                        || !mob.level()
                                .getBlockState(floor)
                                .isFaceSturdy(mob.level(), floor, Direction.UP)) return false;
            }
            return true;
        }

        public double staminaCost(Mob mob) {
            return roll ? 8 : 5;
        }

        public int cooldownTicks() {
            return roll ? 100 : 80;
        }

        public Execution start(Mob mob, LivingEntity target) {
            var patch = EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class);
            if (patch == null) return null;
            mob.getNavigation().stop();
            mob.stopUsingItem();
            mob.setSprinting(false);
            var direction = target.position().subtract(mob.position());
            float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
            long start = mob.level().getGameTime();
            mob.getPersistentData().putLong("GuardDodgeFrom", start + 3);
            mob.getPersistentData().putLong("GuardDodgeUntil", start + (roll ? 10 : 8));
            patch.playAnimationSynchronized(
                    roll ? Animations.BIPED_ROLL_BACKWARD : Animations.BIPED_STEP_BACKWARD, 0);
            return new Execution() {
                public boolean running() {
                    return mob.isAlive()
                            && mob.hurtTime == 0
                            && mob.level().getGameTime() < start + (roll ? 20 : 14);
                }

                public void tick() {}

                public void stop() {
                    mob.getPersistentData().remove("GuardDodgeFrom");
                    mob.getPersistentData().remove("GuardDodgeUntil");
                }
            };
        }
    }

    private GuardSkills() {}
}
