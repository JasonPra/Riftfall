package org.Azkerash.riftfall.mixin;

import net.minecraft.world.damagesource.DamageSource;

import org.Azkerash.riftfall.compat.RollEncumbrance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.api.animation.types.*;
import yesman.epicfight.api.utils.AttackResult.ResultType;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import java.util.function.Function;

@Mixin(value = StaticAnimation.class, remap = false)
public abstract class WeightedRollAnimationMixin {
    @Inject(method = "getPlaySpeed", at = @At("RETURN"), cancellable = true)
    private void riftfall$speed(
            LivingEntityPatch<?> patch,
            DynamicAnimation animation,
            CallbackInfoReturnable<Float> ci) {
        if (RollEncumbrance.isRoll(this) && patch instanceof PlayerPatch<?> player)
            { ci.setReturnValue(ci.getReturnValueF() * RollEncumbrance.profile(player).speed); }
    }

    @Inject(
            method =
                    "getStatesMap(Lyesman/epicfight/world/capabilities/entitypatch/LivingEntityPatch;F)Lyesman/epicfight/api/utils/datastructure/ParameterizedHashMap;",
            at = @At("RETURN"),
            cancellable = true)
    private void riftfall$frames(
            LivingEntityPatch<?> patch,
            float time,
            CallbackInfoReturnable<ParameterizedHashMap<EntityState.StateFactor<?>>> ci) {
        if (RollEncumbrance.isRoll(this)
                && patch instanceof PlayerPatch<?> player
                && !RollEncumbrance.profile(player).invulnerable(time)) {
            var states = new ParameterizedHashMap<EntityState.StateFactor<?>>();
            states.putAll(ci.getReturnValue());
            states.remove(EntityState.ATTACK_RESULT);
            states.remove(EntityState.PROJECTILE_IMPACT_RESULT);
            ci.setReturnValue(states);
        }
    }

    @Inject(
            method =
                    "getState(Lyesman/epicfight/api/animation/types/EntityState$StateFactor;Lyesman/epicfight/world/capabilities/entitypatch/LivingEntityPatch;F)Ljava/lang/Object;",
            at = @At("RETURN"),
            cancellable = true)
    private void riftfall$singleFrame(
            EntityState.StateFactor<?> factor,
            LivingEntityPatch<?> patch,
            float time,
            CallbackInfoReturnable<Object> ci) {
        if (RollEncumbrance.isRoll(this)
                && patch instanceof PlayerPatch<?> player
                && !RollEncumbrance.profile(player).invulnerable(time)) {
            if (factor == EntityState.ATTACK_RESULT)
                { ci.setReturnValue(
                        (Function<DamageSource, ResultType>) source -> ResultType.SUCCESS); }
            else if (factor == EntityState.PROJECTILE_IMPACT_RESULT)
                { ci.setReturnValue((EntityState.ProjectileHitPredicate) (projectile, hit) -> true); }
        }
    }
}
