package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.equipment.player.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(LivingEntity.class)
public abstract class PlayerEquipmentUpdatesMixin implements EquipmentRefreshAccess {
    @Invoker("detectEquipmentUpdates")
    public abstract void riftfall$refreshEquipment();

    @Inject(method = "detectEquipmentUpdates", at = @At("TAIL"))
    private void riftfall$unarmedStats(CallbackInfo ci) {
        if ((Object) this instanceof net.minecraft.server.level.ServerPlayer p)
            { org.Azkerash.riftfall.compat.UnarmedProficiency.update(p); }
    }

    @Inject(method = "handleHandSwap", at = @At("HEAD"), cancellable = true)
    private void riftfall$explicitHands(Map<EquipmentSlot, ItemStack> changes, CallbackInfo ci) {
        if ((Object) this instanceof Player player && EquipmentState.available(player)) {
            ci.cancel();
        }
    }
}
