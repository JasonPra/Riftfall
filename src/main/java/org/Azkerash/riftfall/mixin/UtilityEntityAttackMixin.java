package org.Azkerash.riftfall.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;

import org.Azkerash.riftfall.equipment.player.EquipmentState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class UtilityEntityAttackMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void riftfall$noUtilityMelee(CallbackInfoReturnable<Boolean> ci) {
        var mc = (Minecraft) (Object) this;
        if (mc.player != null
                && !EquipmentState.ready(mc.player)
                && mc.hitResult instanceof EntityHitResult) { ci.setReturnValue(false); }
    }
}
