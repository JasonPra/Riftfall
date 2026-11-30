package org.Azkerash.riftfall.quest;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.*;

/** Only the server can reveal a ticket; another supplier's claims never reach the viewer. */
@EventBusSubscriber(modid = "riftfall")
public record QuestMarkerPayload(ResourceLocation dimension, List<Entry> entries)
        implements CustomPacketPayload {
    public record Entry(int entityId, UUID uuid, QuestMarkers.Marker marker) {}

    public static final Type<QuestMarkerPayload> TYPE =
            new Type<>(ResourceLocation.parse("riftfall:quest_markers"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuestMarkerPayload> CODEC =
            new StreamCodec<>() {
                public QuestMarkerPayload decode(RegistryFriendlyByteBuf b) {
                    var dimension = b.readResourceLocation();
                    int count = b.readVarInt();
                    if (count < 0 || count > 128) {
                        throw new IllegalArgumentException("Too many NPC markers");
                    }
                    var entries = new ArrayList<Entry>();
                    for (int i = 0; i < count; i++) {
                        entries.add(
                                new Entry(
                                        b.readVarInt(),
                                        b.readUUID(),
                                        new QuestMarkers.Marker(
                                                b.readEnum(QuestMarkers.Icon.class),
                                                b.readBoolean())));
                    }
                    return new QuestMarkerPayload(dimension, List.copyOf(entries));
                }

                public void encode(RegistryFriendlyByteBuf b, QuestMarkerPayload payload) {
                    b.writeResourceLocation(payload.dimension);
                    b.writeVarInt(payload.entries.size());
                    for (var entry : payload.entries) {
                        b.writeVarInt(entry.entityId);
                        b.writeUUID(entry.uuid);
                        b.writeEnum(entry.marker.icon());
                        b.writeBoolean(entry.marker.attention());
                    }
                }
            };

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer viewer) || viewer.tickCount % 20 != 0) {
            return;
        }
        var entries = new ArrayList<Entry>();
        for (var npc :
                viewer.serverLevel()
                        .getEntitiesOfClass(Mob.class, viewer.getBoundingBox().inflate(32))) {
            if (!npc.isAlive() || npc.distanceToSqr(viewer) > 32 * 32) {
                continue;
            }
            var marker = QuestProviders.marker(npc, viewer);
            if (marker != null) {
                entries.add(new Entry(npc.getId(), npc.getUUID(), marker));
            }
            if (entries.size() == 128) {
                break;
            }
        }
        PacketDistributor.sendToPlayer(
                viewer,
                new QuestMarkerPayload(
                        viewer.level().dimension().location(), List.copyOf(entries)));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(
                        TYPE,
                        CODEC,
                        (payload, context) ->
                                org.Azkerash.riftfall.client.QuestMarkerRenderer.accept(payload));
    }

    @Override
    public Type<QuestMarkerPayload> type() {
        return TYPE;
    }
}
