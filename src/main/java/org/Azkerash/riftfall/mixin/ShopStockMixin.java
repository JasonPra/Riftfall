package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.kubas.playersystem.data.ShopView;
import dev.kubas.playersystem.shop.ShopRules;

import net.minecraft.server.level.ServerPlayer;

import org.Azkerash.riftfall.compat.ShopIconPayload;
import org.Azkerash.riftfall.compat.ShopStock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.shop.ShopService", remap = false)
public abstract class ShopStockMixin {
    @WrapOperation(
            method = "offered",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/kubas/playersystem/shop/ShopRules;draw(Ljava/util/List;IIJ)Ljava/util/List;"))
    private static List<String> riftfall$expandedStock(
            List<ShopRules.Candidate> candidates,
            int rank,
            int count,
            long seed,
            Operation<List<String>> original,
            ServerPlayer player) {
        return original.call(candidates, rank, ShopStock.capacity(player, count), seed);
    }

    @Inject(method = "view", at = @At("RETURN"))
    private static void riftfall$icons(
            ServerPlayer player, CallbackInfoReturnable<ShopView> callback) {
        ShopIconPayload.send(player, callback.getReturnValue());
    }
}
