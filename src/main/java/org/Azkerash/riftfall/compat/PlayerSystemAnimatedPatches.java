package org.Azkerash.riftfall.compat;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.SwordItem;

import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.world.capabilities.entitypatch.HumanoidMobPatch;
import yesman.epicfight.world.capabilities.entitypatch.mob.*;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors;

/** Keep native ranged/weapon support, specializing ordinary humanoid melee and locomotion. */
final class PlayerSystemAnimatedPatches {
    static final class OrcWarrior extends VindicatorPatch<PathfinderMob> {
        private boolean deathStarted;
        private static final net.minecraft.resources.ResourceLocation POISE =
                net.minecraft.resources.ResourceLocation.parse("riftfall:orc_poise");
        private static final double INNATE_STUN_ARMOR = 6;

        OrcWarrior(PathfinderMob mob) {
            super(mob);
        }

        @Override
        public void onJoinWorld(
                PathfinderMob entity, net.minecraft.world.level.Level level, boolean worldgen) {
            super.onJoinWorld(entity, level, worldgen);
            if (!level.isClientSide) {
                var armor =
                        entity.getAttribute(
                                yesman.epicfight.registry.entries.EpicFightAttributes.STUN_ARMOR);
                if (armor != null && !armor.hasModifier(POISE)) {
                    // Transient and keyed: restored for existing saves, never stacked on reload.
                    armor.addTransientModifier(
                            new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                    POISE,
                                    INNATE_STUN_ARMOR,
                                    net.minecraft.world.entity.ai.attributes.AttributeModifier
                                            .Operation.ADD_VALUE));
                }
                setDefaultStunReduction(
                        net.minecraft.world.entity.EquipmentSlot.CHEST,
                        net.minecraft.world.item.ItemStack.EMPTY,
                        net.minecraft.world.item.ItemStack.EMPTY);
                stunTimeReduction = Math.max(stunTimeReduction, stunTimeReductionDefault);
            }
        }

        @Override
        public void initAnimator(Animator animator) {
            super.initAnimator(animator);
            OrcWarriorAnimations.living(animator);
        }

        @Override
        protected void setWeaponMotions() {
            super.setWeaponMotions();
            weaponLivingMotions.clear();
        }

        @Override
        protected CombatBehaviors.Builder<HumanoidMobPatch<?>> getHoldingItemWeaponMotionBuilder() {
            return yesman.epicfight.gameasset.MobCombatBehaviors.HUMANOID_ONEHAND_TOOLS;
        }

        @Override
        public yesman.epicfight.api.animation.AnimationManager.AnimationAccessor<
                        ? extends yesman.epicfight.api.animation.types.StaticAnimation>
                getHitAnimation(yesman.epicfight.world.damagesource.StunType type) {
            return switch (type) {
                case NONE -> null;
                case KNOCKDOWN -> OrcWarriorAnimations.KNOCKDOWN;
                default -> OrcWarriorAnimations.HURT;
            };
        }

        @Override
        public boolean applyStun(yesman.epicfight.world.damagesource.StunType type, float time) {
            if (type != yesman.epicfight.world.damagesource.StunType.NONE) {
                if (NativeOrcCast.committed(original)) {
                    return false;
                }
                NativeOrcCast.interrupt(original);
            }
            return super.applyStun(type, time);
        }

        @Override
        public void knockBackEntity(net.minecraft.world.phys.Vec3 source, float strength) {
            // Epic Fight also has a direct knockback path outside LivingKnockBackEvent.
            if (!NativeOrcCast.committed(original)) {
                super.knockBackEntity(source, strength);
            }
        }

        @Override
        public void onDeath(net.minecraft.world.damagesource.DamageSource source) {
            deathStarted = true;
            NativeOrcCast.clear(original);
            super.onDeath(source);
        }

        @Override
        public void preTick() {
            if (original.isDeadOrDying() && !deathStarted) {
                deathStarted = true;
                NativeOrcCast.clear(original);
                getAnimator().playDeathAnimation();
            }
            super.preTick();
        }
    }

    static final class Zombie extends ZombiePatch<PathfinderMob> {
        Zombie(PathfinderMob mob) {
            super(mob);
        }

        @Override
        public void initAnimator(Animator animator) {
            super.initAnimator(animator);
            PlayerSystemAnimations.living(animator, original);
        }

        @Override
        protected CombatBehaviors.Builder<HumanoidMobPatch<?>> getHoldingItemWeaponMotionBuilder() {
            return ordinaryWeapon(original)
                    ? PlayerSystemAnimations.melee(original)
                    : super.getHoldingItemWeaponMotionBuilder();
        }
    }

    static final class Skeleton extends SkeletonPatch<PathfinderMob> {
        Skeleton(PathfinderMob mob) {
            super(mob);
        }

        @Override
        public void initAnimator(Animator animator) {
            super.initAnimator(animator);
            PlayerSystemAnimations.living(animator, original);
        }

        @Override
        protected CombatBehaviors.Builder<HumanoidMobPatch<?>> getHoldingItemWeaponMotionBuilder() {
            return ordinaryWeapon(original)
                    ? PlayerSystemAnimations.melee(original)
                    : super.getHoldingItemWeaponMotionBuilder();
        }
    }

    static final class WitherSkeleton extends WitherSkeletonPatch<PathfinderMob> {
        WitherSkeleton(PathfinderMob mob) {
            super(mob);
        }

        @Override
        public void initAnimator(Animator animator) {
            super.initAnimator(animator);
            PlayerSystemAnimations.living(animator, original);
        }

        @Override
        protected CombatBehaviors.Builder<HumanoidMobPatch<?>> getHoldingItemWeaponMotionBuilder() {
            return ordinaryWeapon(original)
                    ? PlayerSystemAnimations.melee(original)
                    : super.getHoldingItemWeaponMotionBuilder();
        }
    }

    private static boolean ordinaryWeapon(PathfinderMob mob) {
        var item = mob.getMainHandItem();
        return item.isEmpty()
                || item.getItem() instanceof SwordItem
                || item.getItem() instanceof AxeItem;
    }

    private PlayerSystemAnimatedPatches() {}
}
