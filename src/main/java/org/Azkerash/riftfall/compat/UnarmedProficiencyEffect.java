package org.Azkerash.riftfall.compat;

import com.mojang.serialization.MapCodec;

import dev.kubas.playersystem.skill.effect.*;

import net.minecraft.network.chat.Component;

public final class UnarmedProficiencyEffect implements SkillEffectType {
    public record Data() implements SkillEffectData {
        public SkillEffectType type() {
            return ShopStockEffect.UNARMED.get();
        }
    }

    public MapCodec<Data> codec() {
        return MapCodec.unit(new Data());
    }

    public Component describe(SkillEffectData data, double value, int level) {
        return Component.translatable(
                "effect.riftfall.unarmed_proficiency",
                UnarmedProgress.level(level),
                Math.round(UnarmedProgress.speed(level) * 100),
                Math.round(UnarmedProgress.damage(level) * 100));
    }
}
