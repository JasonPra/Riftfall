package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.entity.EntityType;

import org.Azkerash.riftfall.association.AssociationEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create the replacement before the spawner assigns its timer, destination and llama escorts. */
@Mixin(net.minecraft.world.entity.npc.WanderingTraderSpawner.class)
public abstract class WanderingMerchantSpawnerMixin {
    @ModifyExpressionValue(
            method = "*",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/world/entity/EntityType;WANDERING_TRADER:Lnet/minecraft/world/entity/EntityType;"))
    private static EntityType<?> riftfall$merchant(EntityType<?> original) {
        return AssociationEntities.MERCHANT.get();
    }
}
