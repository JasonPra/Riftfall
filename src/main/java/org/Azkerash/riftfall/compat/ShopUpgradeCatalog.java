package org.Azkerash.riftfall.compat;

import dev.kubas.playersystem.data.SkillView;
import dev.kubas.playersystem.skill.*;

import net.minecraft.resources.ResourceLocation;

import java.util.*;

/**
 * Catalogue visibility for coin-only stock upgrades; the native learning gate remains unchanged.
 */
public final class ShopUpgradeCatalog {
    private static final Set<String> IDS =
            Set.of("expanded_shop_1", "expanded_shop_2", "expanded_shop_3");

    public static boolean isUpgrade(ResourceLocation id) {
        return id != null && id.getNamespace().equals("riftfall") && IDS.contains(id.getPath());
    }

    public static List<SkillView.Learnable> learnable(
            List<SkillView.Learnable> original,
            SkillState state,
            Collection<SkillDefinition> definitions) {
        var result = new ArrayList<>(original);
        for (var def : definitions) {
            if (!isUpgrade(def.id())
                    || state.owns(def.id())
                    || !state.owned().keySet().containsAll(def.parents())
                    || result.stream().anyMatch(row -> row.id().equals(def.id()))) {
                continue;
            }
            result.add(
                    new SkillView.Learnable(
                            def.id(),
                            def.rarity(),
                            def.kind(),
                            0,
                            def.cost(),
                            def.cooldownTicks(),
                            def.maxLevel(),
                            SkillView.key(def.id(), "name"),
                            SkillView.key(def.id(), "desc"),
                            SkillCategory.of(def),
                            def.exalted()));
        }
        return result;
    }

    public static List<SkillView.Locked> locked(
            List<SkillView.Locked> original,
            SkillState state,
            Collection<SkillDefinition> definitions) {
        var result = new ArrayList<>(original);
        for (var def : definitions) {
            if (!isUpgrade(def.id())
                    || state.owns(def.id())
                    || result.stream().anyMatch(row -> row.id().equals(def.id()))) {
                continue;
            }
            var missing = def.parents().stream().filter(id -> !state.owns(id)).toList();
            if (missing.isEmpty()) {
                continue;
            }
            result.add(
                    new SkillView.Locked(
                            def.id(),
                            def.rarity(),
                            def.kind(),
                            0,
                            def.cost(),
                            def.cooldownTicks(),
                            def.maxLevel(),
                            SkillView.Reason.parents(missing),
                            SkillView.key(def.id(), "name"),
                            SkillView.key(def.id(), "desc"),
                            SkillCategory.of(def),
                            def.exalted()));
        }
        return result;
    }

    private ShopUpgradeCatalog() {}
}
