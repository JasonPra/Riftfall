package org.Azkerash.riftfall.equipment.player;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record NextLoadoutPayload() implements CustomPacketPayload {
    public static final Type<NextLoadoutPayload> TYPE =
            new Type<>(ResourceLocation.parse("riftfall:next_loadout"));

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(
                        TYPE,
                        StreamCodec.unit(new NextLoadoutPayload()),
                        (p, c) -> {
                            if (c.player() instanceof ServerPlayer player)
                                { EquipmentState.next(player); }
                        });
    }

    @Override
    public Type<NextLoadoutPayload> type() {
        return TYPE;
    }
}
