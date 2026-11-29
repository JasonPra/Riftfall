package org.Azkerash.riftfall.compat;

import dev.kubas.playersystem.skill.SkillApi;

import net.minecraft.server.level.ServerPlayer;

public final class ShopStock {
    public static final int MAX_OFFERS = 16;

    public static int capacity(int base, int tier) {
        return Math.clamp(base, 1, 4) + 4 * Math.clamp(tier, 0, 3);
    }

    public static int capacity(ServerPlayer player, int base) {
        ExpandedStock.migrate(player);
        var skills = SkillApi.get(player);
        int extra = 0;
        for (var id : skills.owned().keySet()) {
            if (skills.isDisabled(id)) {
                continue;
            }
            var definition = SkillApi.definition(id);
            if (definition.isPresent()) {
                for (var effect : definition.get().effects()) {
                    if (effect.data() instanceof ShopStockEffect.Data stock) {
                        extra = Math.max(extra, stock.slots() * skills.level(id));
                    }
                }
            }
        }
        return Math.min(MAX_OFFERS, Math.clamp(base, 1, 4) + extra);
    }

    private ShopStock() {}
}
