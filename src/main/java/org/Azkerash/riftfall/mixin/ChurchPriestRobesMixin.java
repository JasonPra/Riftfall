package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.association.ChurchPriest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The replacement cleric outfit represents native priest robes without baking their Geo armor. */
@Mixin({
    yesman.epicfight.client.renderer.patched.layer.WearableItemLayer.class,
    net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer.class
})
public abstract class ChurchPriestRobesMixin {
    @ModifyExpressionValue(
            method = "*",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack riftfall$clericRobes(
            ItemStack stack, @Local(argsOnly = true) LivingEntity wearer) {
        return wearer instanceof ChurchPriest
                        && stack.getItem()
                                instanceof io.redspace.ironsspellbooks.item.armor.PriestArmorItem
                ? ItemStack.EMPTY
                : stack;
    }
}
