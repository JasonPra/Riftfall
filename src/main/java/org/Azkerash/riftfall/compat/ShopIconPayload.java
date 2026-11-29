package org.Azkerash.riftfall.compat;

import dev.kubas.playersystem.data.ShopView;
import dev.kubas.playersystem.shop.ShopEntry;
import dev.kubas.playersystem.shop.ShopService;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.*;

/** Server-authoritative item previews; includes spell/skill components, never accepts purchases. */
public record ShopIconPayload(Map<ResourceLocation, ItemStack> icons)
        implements CustomPacketPayload {
    private static final int LIMIT = ShopStock.MAX_OFFERS + ShopView.MAX_BASICS;
    private static final Map<ServerPlayer, Map<ResourceLocation, ItemStack>> SENT =
            new WeakHashMap<>();
    public static final Type<ShopIconPayload> TYPE =
            new Type<>(ResourceLocation.parse("riftfall:shop_icons"));

    public ShopIconPayload {
        if (icons.size() > LIMIT) {
            throw new IllegalArgumentException("Too many shop icons");
        }
        var copy = new LinkedHashMap<ResourceLocation, ItemStack>();
        icons.forEach((id, stack) -> copy.put(id, stack.copy()));
        icons = Collections.unmodifiableMap(copy);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ShopIconPayload> CODEC =
            new StreamCodec<>() {
                public ShopIconPayload decode(RegistryFriendlyByteBuf buffer) {
                    int size = buffer.readVarInt();
                    if (size < 0 || size > LIMIT) {
                        throw new io.netty.handler.codec.DecoderException(
                                "Shop icon count out of range");
                    }
                    var icons = new LinkedHashMap<ResourceLocation, ItemStack>();
                    for (int i = 0; i < size; i++) {
                        icons.put(
                                buffer.readResourceLocation(),
                                ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
                    }
                    return new ShopIconPayload(icons);
                }

                public void encode(RegistryFriendlyByteBuf buffer, ShopIconPayload payload) {
                    buffer.writeVarInt(payload.icons.size());
                    payload.icons.forEach(
                            (id, stack) -> {
                                buffer.writeResourceLocation(id);
                                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, stack);
                            });
                }
            };

    /** Display-only stacks; effect purchases still use the native server reward path. */
    static ItemStack preview(ShopEntry entry) {
        var stack = entry.stack();
        if (!stack.isEmpty()
                || !entry.id().equals(ResourceLocation.parse("player_system:minor_stat_elixir"))) {
            return stack;
        }
        stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable(entry.nameKey()));
        stack.set(
                DataComponents.POTION_CONTENTS,
                new PotionContents(Optional.empty(), Optional.of(0xC778EF), List.of()));
        stack.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
        var effect = entry.effect().orElse(null);
        if (effect != null
                && effect.type().equals(ResourceLocation.parse("player_system:free_points"))) {
            stack.set(
                    DataComponents.LORE,
                    new ItemLore(
                            List.of(
                                    Component.translatable(
                                            "player_system.quest.reward.free_points",
                                            effect.amount()))));
        }
        return stack;
    }

    public static void send(ServerPlayer player, ShopView view) {
        var icons = new LinkedHashMap<ResourceLocation, ItemStack>();
        java.util.stream.Stream.concat(view.offers().stream(), view.basics().stream())
                .forEach(
                        offer -> {
                            var id = ResourceLocation.tryParse(offer.entry());
                            var entry = id == null ? null : ShopService.entries().get(id);
                            if (entry != null) {
                                var preview = preview(entry);
                                if (!preview.isEmpty()) {
                                    icons.put(id, preview);
                                }
                            }
                        });
        var previous = SENT.get(player);
        boolean same =
                previous != null
                        && previous.keySet().equals(icons.keySet())
                        && icons.entrySet().stream()
                                .allMatch(
                                        e ->
                                                ItemStack.matches(
                                                        e.getValue(), previous.get(e.getKey())));
        if (!same) {
            var payload = new ShopIconPayload(icons);
            SENT.put(player, payload.icons);
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(
                        TYPE,
                        CODEC,
                        (payload, context) ->
                                org.Azkerash.riftfall.client.shop.ShopIcons.accept(payload.icons));
    }

    @Override
    public Type<ShopIconPayload> type() {
        return TYPE;
    }
}
