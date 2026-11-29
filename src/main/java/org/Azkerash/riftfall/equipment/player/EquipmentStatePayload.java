package org.Azkerash.riftfall.equipment.player;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.*;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.UUID;

public record EquipmentStatePayload(int entityId, UUID uuid, boolean utility, int pair)
        implements CustomPacketPayload {
    public static final Type<EquipmentStatePayload> TYPE =
            new Type<>(ResourceLocation.parse("riftfall:equipment_state"));

    public EquipmentStatePayload {
        if (pair < 0 || pair > 1) { throw new IllegalArgumentException("Invalid loadout"); }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentStatePayload> CODEC =
            new StreamCodec<>() {
                public EquipmentStatePayload decode(RegistryFriendlyByteBuf b) {
                    return new EquipmentStatePayload(
                            b.readVarInt(), b.readUUID(), b.readBoolean(), b.readVarInt());
                }

                public void encode(RegistryFriendlyByteBuf b, EquipmentStatePayload p) {
                    b.writeVarInt(p.entityId);
                    b.writeUUID(p.uuid);
                    b.writeBoolean(p.utility);
                    b.writeVarInt(p.pair);
                }
            };

    public static EquipmentStatePayload of(Player p) {
        return new EquipmentStatePayload(
                p.getId(), p.getUUID(), !EquipmentState.ready(p), EquipmentState.pair(p));
    }

    public static void send(ServerPlayer p) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(
                        TYPE,
                        CODEC,
                        (p, c) -> {
                            var e = c.player().level().getEntity(p.entityId);
                            if (e instanceof Player player && player.getUUID().equals(p.uuid)) {
                                player.getPersistentData()
                                        .putBoolean(EquipmentState.UTILITY, p.utility);
                                player.getPersistentData().putInt(EquipmentState.PAIR, p.pair);
                            }
                        });
    }

    @Override
    public Type<EquipmentStatePayload> type() {
        return TYPE;
    }
}
