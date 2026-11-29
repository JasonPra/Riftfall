package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;

import org.Azkerash.riftfall.compat.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

@Mixin(value = Skill.class, remap = false)
public abstract class WeightedRollStaminaMixin {
    @WrapOperation(
            method = "getDefaultConsumptionAmount",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lyesman/epicfight/world/capabilities/entitypatch/player/PlayerPatch;getModifiedStaminaConsume(F)F"))
    private float riftfall$cost(PlayerPatch<?> player, float amount, Operation<Float> original) {
        // Keep the native weight penalty once, then apply the roll-tier surcharge.
        return (Object) this == EpicFightSkills.ROLL.get()
                ? original.call(player, amount)
                        * RollLoad.tier(RollEncumbrance.equipmentWeight(player)).stamina
                : original.call(player, amount);
    }
}
