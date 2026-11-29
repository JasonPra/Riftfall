package org.Azkerash.riftfall.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.equipment.player.EquipmentState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Player.class)
public abstract class PlayerEquipmentHandsMixin {
    @Inject(method = "getItemBySlot", at = @At("HEAD"), cancellable = true)
    private void riftfall$hand(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> ci) {
        var player = (Player) (Object) this;
        if (slot.getType() == EquipmentSlot.Type.HAND && EquipmentState.available(player)) {
            if (EquipmentState.ready(player)) {
                ci.setReturnValue(
                        EquipmentState.hand(
                                player,
                                slot == EquipmentSlot.MAINHAND
                                        ? InteractionHand.MAIN_HAND
                                        : InteractionHand.OFF_HAND));
            } else if (slot == EquipmentSlot.OFFHAND) {
                ci.setReturnValue(ItemStack.EMPTY);
            }
        }
    }

    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
    private void riftfall$setHand(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        var player = (Player) (Object) this;
        if (slot.getType() == EquipmentSlot.Type.HAND
                && EquipmentState.available(player)
                && EquipmentState.ready(player)) {
            EquipmentState.setHand(
                    player,
                    slot == EquipmentSlot.MAINHAND
                            ? InteractionHand.MAIN_HAND
                            : InteractionHand.OFF_HAND,
                    stack);
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void riftfall$utilityAttack(Entity target, CallbackInfo ci) {
        var p = (Player) (Object) this;
        if (p instanceof net.minecraft.server.level.ServerPlayer server) {
            org.Azkerash.riftfall.compat.UnarmedProficiency.update(server);
        }
        if (!EquipmentState.ready(p)) {
            ci.cancel();
        }
    }
}
