package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.entity.EntityType;

import org.Azkerash.riftfall.association.AssociationEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Exact type checks in the village AI must recognize the replacement residents. */
@Mixin({
    net.minecraft.world.entity.ai.behavior.SocializeAtBell.class,
    net.minecraft.world.entity.ai.behavior.TradeWithVillager.class,
    net.minecraft.world.entity.ai.behavior.VillagerGoalPackages.class,
    net.minecraft.world.entity.ai.behavior.VillagerMakeLove.class,
    net.minecraft.world.entity.ai.sensing.VillagerBabiesSensor.class,
    net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal.class,
    net.minecraft.world.entity.monster.ZombieVillager.class
})
public abstract class VillageResidentBrainMixin {
    @ModifyExpressionValue(
            method = "*",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/world/entity/EntityType;VILLAGER:Lnet/minecraft/world/entity/EntityType;"))
    private static EntityType<?> riftfall$residents(EntityType<?> original) {
        return AssociationEntities.RESIDENT.get();
    }
}
