package org.Azkerash.riftfall.compat;

import dev.kubas.playersystem.api.PlayerSystemApi;
import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.PanelActionHandlers;
import dev.kubas.playersystem.quest.QuestApi;
import dev.kubas.playersystem.rank.Rank;
import dev.kubas.playersystem.shop.*;
import dev.kubas.playersystem.skill.*;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/** Paid, grade-gated progression for a single persistent stock skill. */
public final class ExpandedStock {
    public static final ResourceLocation ID = ResourceLocation.parse("riftfall:expanded_shop");

    public static long price(int tier) {
        return switch (tier) {
            case 1 -> 1656;
            case 2 -> 3312;
            case 3 -> 6624;
            default -> 0;
        };
    }

    public static String grade(int tier) {
        return switch (tier) {
            case 1 -> "G+";
            case 2 -> "F+";
            case 3 -> "E+";
            default -> "";
        };
    }

    public static ResourceLocation legacy(int tier) {
        return ResourceLocation.parse("riftfall:expanded_shop_" + tier);
    }

    public static SkillState migrated(SkillState state) {
        int level = state.level(ID);
        boolean found = false;
        var owned = new HashMap<>(state.owned());
        var disabled = new ArrayList<>(state.disabled());
        for (int tier = 1; tier <= 3; tier++) {
            var old = legacy(tier);
            if (state.owns(old)) {
                found = true;
                level = Math.max(level, tier);
                owned.remove(old);
            }
            disabled.remove(old);
        }
        if (!found) {
            return state;
        }
        owned.put(ID, Math.min(3, level));
        return state.withOwned(owned)
                .withDisabled(disabled)
                .withPinned(migratedReferences(state.pinned()))
                .withSeen(migratedReferences(state.seen()))
                .withUnlocked(migratedReferences(state.unlocked()));
    }

    private static List<ResourceLocation> migratedReferences(List<ResourceLocation> ids) {
        return ids.stream()
                .map(
                        id ->
                                id.equals(legacy(1)) || id.equals(legacy(2)) || id.equals(legacy(3))
                                        ? ID
                                        : id)
                .distinct()
                .toList();
    }

    public static void migrate(ServerPlayer player) {
        var state = SkillApi.get(player);
        var next = migrated(state);
        if (next != state) {
            SkillApi.set(player, next);
        }
    }

    public static ShopView.SkillOffer offer(int owned, int rank) {
        int tier = owned + 1;
        if (tier > 3) {
            return null;
        }
        var status =
                rank >= Rank.parse(grade(tier)).orElseThrow().index()
                        ? SkillShopRules.Status.BUYABLE
                        : SkillShopRules.Status.NEED_RANK;
        return new ShopView.SkillOffer(
                ID.toString(),
                "G",
                price(tier),
                status.ordinal(),
                grade(tier),
                SkillCategory.SYSTEM);
    }

    public static List<ShopView.SkillOffer> offers(
            ServerPlayer player, List<ShopView.SkillOffer> original) {
        migrate(player);
        var result = new ArrayList<>(original);
        result.removeIf(
                o ->
                        o.skill().equals(ID.toString())
                                || o.skill().startsWith("riftfall:expanded_shop_"));
        if (PlayerSystemApi.isAwakened(player)) {
            var offer =
                    offer(
                            SkillApi.get(player).level(ID),
                            PlayerSystemApi.get(player).rank().index());
            if (offer != null) {
                result.add(offer);
            }
        }
        return result;
    }

    public static SkillShopRules.Buy buy(ServerPlayer player) {
        migrate(player);
        if (!PanelActionHandlers.canAct(player)
                || !PlayerSystemApi.isAwakened(player)
                || !SkillShopService.inPlace(player)) {
            return SkillShopRules.Buy.NOT_HERE;
        }
        var state = SkillApi.get(player);
        int tier = state.level(ID) + 1;
        if (tier > 3) {
            return SkillShopRules.Buy.OWNED;
        }
        if (PlayerSystemApi.get(player).rank().index()
                < Rank.parse(grade(tier)).orElseThrow().index()) {
            player.displayClientMessage(
                    Component.translatable("shop.riftfall.upgrade.need_grade", grade(tier)), true);
            return SkillShopRules.Buy.NEED_RANK;
        }
        if (!QuestApi.spendCurrency(player, price(tier))) {
            player.displayClientMessage(
                    Component.translatable("message.player_system.skillshop.refused.no_coins"),
                    true);
            return SkillShopRules.Buy.NO_COINS;
        }
        var owned = new HashMap<>(state.owned());
        owned.put(ID, tier);
        SkillApi.set(player, state.withOwned(owned));
        player.displayClientMessage(
                Component.translatable("shop.riftfall.upgrade.bought", roman(tier)), true);
        PlayerDataSync.send(player);
        return SkillShopRules.Buy.OK;
    }

    public static String roman(int tier) {
        return switch (tier) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> "";
        };
    }

    private ExpandedStock() {}
}
