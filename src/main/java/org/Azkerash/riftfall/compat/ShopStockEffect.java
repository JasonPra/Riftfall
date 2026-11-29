package org.Azkerash.riftfall.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import dev.kubas.playersystem.registry.PsRegistries;
import dev.kubas.playersystem.skill.effect.SkillEffectData;
import dev.kubas.playersystem.skill.effect.SkillEffectType;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A real passive effect consumed by stock selection, rather than an unrelated dummy bonus. */
public final class ShopStockEffect implements SkillEffectType {
    public static final DeferredRegister<SkillEffectType> TYPES =
            DeferredRegister.create(PsRegistries.SKILL_EFFECT_TYPE_KEY, "riftfall");
    public static final DeferredHolder<SkillEffectType, ShopStockEffect> TYPE =
            TYPES.register("shop_stock", ShopStockEffect::new);

    public static final DeferredHolder<SkillEffectType, UnarmedProficiencyEffect> UNARMED =
            TYPES.register("unarmed_proficiency", UnarmedProficiencyEffect::new);

    public record Data(int slots) implements SkillEffectData {
        public static final MapCodec<Data> CODEC =
                Codec.intRange(1, 12).fieldOf("slots").xmap(Data::new, Data::slots);

        @Override
        public SkillEffectType type() {
            return TYPE.get();
        }
    }

    @Override
    public MapCodec<Data> codec() {
        return Data.CODEC;
    }

    @Override
    public Component describe(SkillEffectData data, double value, int level) {
        return Component.translatable(
                "effect.riftfall.shop_stock", ((Data) data).slots() * Math.max(1, level));
    }
}
