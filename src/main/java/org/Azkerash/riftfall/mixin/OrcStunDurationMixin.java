package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.Mob;

import org.Azkerash.riftfall.compat.NativeOrcCast;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.types.entity.ApplyStunEvent;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.damagesource.StunType;

/** Epic Fight 21.17.3.1 omits the constructor assignment for stunTime. */
@Mixin(value = ApplyStunEvent.class, remap = false)
public abstract class OrcStunDurationMixin {
    @Shadow private float stunTime;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void riftfall$duration(
            LivingEntityPatch<?> patch,
            StunType type,
            AssetAccessor<? extends StaticAnimation> animation,
            float time,
            CallbackInfo ci) {
        if (patch.getOriginal() instanceof Mob mob && NativeOrcCast.isOrc(mob)) { stunTime = time; }
    }
}
