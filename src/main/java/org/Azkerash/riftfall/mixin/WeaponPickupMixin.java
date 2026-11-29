package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.equipment.player.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class WeaponPickupMixin {
    @Inject(
            method = "add(ILnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void riftfall$backpack(int index, ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (WeaponEquipment.hotbarWeapon(stack))
            { ci.setReturnValue(EquipmentInventory.insertBackpack((Inventory) (Object) this, stack)); }
    }
}
