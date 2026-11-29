package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;

import org.Azkerash.riftfall.equipment.player.WeaponEquipment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class WeaponHotbarSwapMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void riftfall$numberSwap(
            int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        if (type != ClickType.SWAP) { return; }
        var menu = (AbstractContainerMenu) (Object) this;
        if (button == 40
                || button >= 0
                        && button < 9
                        && slotId >= 0
                        && slotId < menu.slots.size()
                        && WeaponEquipment.hotbarWeapon(menu.getSlot(slotId).getItem()))
            { ci.cancel(); }
    }
}
