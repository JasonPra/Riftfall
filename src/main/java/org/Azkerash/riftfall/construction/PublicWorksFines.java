package org.Azkerash.riftfall.construction;

import dev.kubas.playersystem.quest.QuestApi;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** One small fine per placement action, paid into the finite village treasury. */
@EventBusSubscriber(modid = "riftfall")
public final class PublicWorksFines {
    public static void issue(ServerPlayer player, long village) {
        if (player.isCreative() || player.isSpectator()) return;
        var data = player.getPersistentData();
        var debt = data.getCompound("VillagePlacementFines");
        String key = player.serverLevel().dimension().location() + "|" + village;
        debt.putLong(key, Math.min(Long.MAX_VALUE - 1, debt.getLong(key)) + 1);
        data.put("VillagePlacementFines", debt);
        collect(player);
        player.sendSystemMessage(Component.translatable("message.riftfall.public_placement_fine"));
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p
                && p.tickCount % 100 == 0
                && !p.isCreative()
                && !p.isSpectator()) collect(p);
    }

    @SubscribeEvent
    public static void clone(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
        var debt = event.getOriginal().getPersistentData().getCompound("VillagePlacementFines");
        if (!debt.isEmpty())
            event.getEntity().getPersistentData().put("VillagePlacementFines", debt.copy());
    }

    private static void collect(ServerPlayer player) {
        var debts = player.getPersistentData().getCompound("VillagePlacementFines");
        for (String key : new java.util.ArrayList<>(debts.getAllKeys())) {
            var split = key.split("\\|", 2);
            if (split.length != 2) continue;
            var dimension = net.minecraft.resources.ResourceLocation.tryParse(split[0]);
            if (dimension == null) continue;
            var level =
                    player.server.getLevel(
                            net.minecraft.resources.ResourceKey.create(
                                    net.minecraft.core.registries.Registries.DIMENSION, dimension));
            if (level == null) continue;
            long village;
            try {
                village = Long.parseLong(split[1]);
            } catch (NumberFormatException invalid) {
                continue;
            }
            var root = VillageConstructionData.get(level).village(village);
            long reserve = NpcAccounts.reserve(root),
                    due = debts.getLong(key),
                    paid =
                            Math.min(
                                    due,
                                    Math.min(QuestApi.currency(player), Long.MAX_VALUE - reserve));
            if (paid > 0 && QuestApi.spendCurrency(player, paid)) {
                root.putLong("Reserve", reserve + paid);
                VillageConstructionData.get(level).setDirty();
                due -= paid;
            }
            if (due <= 0) debts.remove(key);
            else debts.putLong(key, due);
        }
    }

    private PublicWorksFines() {}
}
