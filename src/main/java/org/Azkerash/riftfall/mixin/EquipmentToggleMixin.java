package org.Azkerash.riftfall.mixin;

import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import org.Azkerash.riftfall.equipment.player.EquipmentState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class EquipmentToggleMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void riftfall$swap(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
            net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread(
                    packet, (ServerGamePacketListenerImpl) (Object) this, player.serverLevel());
            player.resetLastActionTime();
            if (!org.Azkerash.riftfall.justice.JailService.offerSurrender(player)) {
                EquipmentState.toggle(player);
            }
            ci.cancel();
        }
    }
}
