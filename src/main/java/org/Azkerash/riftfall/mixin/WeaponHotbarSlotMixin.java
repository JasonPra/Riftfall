package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.equipment.player.WeaponEquipment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class WeaponHotbarSlotMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void riftfall$noWeapons(ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        var slot = (Slot) (Object) this;
        if (slot.container instanceof Inventory
                && slot.getContainerSlot() < 9
                && WeaponEquipment.hotbarWeapon(stack)) { ci.setReturnValue(false); }
    }
}
