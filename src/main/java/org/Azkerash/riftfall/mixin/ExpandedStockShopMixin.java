package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.kubas.playersystem.data.ShopView;
import dev.kubas.playersystem.shop.SkillShopRules;

import net.minecraft.server.level.ServerPlayer;

import org.Azkerash.riftfall.compat.ExpandedStock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.shop.SkillShopService", remap = false)
public abstract class ExpandedStockShopMixin {
    @ModifyReturnValue(method = "offers", at = @At("RETURN"))
    private static List<ShopView.SkillOffer> riftfall$stockOffer(
            List<ShopView.SkillOffer> original, ServerPlayer player) {
        return org.Azkerash.riftfall.compat.UnarmedProficiency.offers(
                player, ExpandedStock.offers(player, original));
    }

    @Inject(method = "buy", at = @At("HEAD"), cancellable = true)
    private static void riftfall$buyStock(
            ServerPlayer player, String id, CallbackInfoReturnable<SkillShopRules.Buy> callback) {
        if (org.Azkerash.riftfall.compat.UnarmedProficiency.ID.toString().equals(id)) {
            callback.setReturnValue(org.Azkerash.riftfall.compat.UnarmedProficiency.buy(player));
        } else if (ExpandedStock.ID.toString().equals(id)) {
            callback.setReturnValue(ExpandedStock.buy(player));
        }
    }
}
