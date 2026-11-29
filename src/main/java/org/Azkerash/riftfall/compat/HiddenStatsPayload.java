package org.Azkerash.riftfall.compat;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.*;

/** Read-only live totals, independent of the five spendable Player System attributes. */
@EventBusSubscriber(modid = "riftfall")
public record HiddenStatsPayload(double luck) implements CustomPacketPayload {
    public static final Type<HiddenStatsPayload> TYPE =
            new Type<>(ResourceLocation.parse("riftfall:hidden_stats"));
    private static final Map<ServerPlayer, Double> SENT = new WeakHashMap<>();

    public HiddenStatsPayload {
        if (!Double.isFinite(luck)) {
            throw new IllegalArgumentException("Non-finite Luck");
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, HiddenStatsPayload> CODEC =
            new StreamCodec<>() {
                public HiddenStatsPayload decode(RegistryFriendlyByteBuf buffer) {
                    return new HiddenStatsPayload(buffer.readDouble());
                }

                public void encode(RegistryFriendlyByteBuf buffer, HiddenStatsPayload payload) {
                    buffer.writeDouble(payload.luck);
                }
            };

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            double luck = player.getAttributeValue(Attributes.LUCK);
            var previous = SENT.get(player);
            if (previous == null || Double.compare(previous, luck) != 0) {
                SENT.put(player, luck);
                PacketDistributor.sendToPlayer(player, new HiddenStatsPayload(luck));
            }
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(
                        TYPE,
                        CODEC,
                        (payload, context) ->
                                org.Azkerash.riftfall.client.shop.HiddenStats.accept(payload.luck));
    }

    @Override
    public Type<HiddenStatsPayload> type() {
        return TYPE;
    }
}
