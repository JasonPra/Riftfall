package org.Azkerash.riftfall.association;

import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CivicParticles {
    public static final DeferredRegister<ParticleType<?>> TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, "riftfall");
    public static final java.util.function.Supplier<SimpleParticleType> COIN =
            TYPES.register("association_coin", () -> new SimpleParticleType(false));

    public static void paid(LivingEntity npc, long amount) {
        if (amount > 0 && npc.level() instanceof ServerLevel level) {
            level.sendParticles(
                    COIN.get(),
                    npc.getX(),
                    npc.getY() + npc.getBbHeight() * .65,
                    npc.getZ(),
                    6,
                    .22,
                    .3,
                    .22,
                    .012);
        }
    }

    public static void reputation(LivingEntity npc) {
        if (npc.level() instanceof ServerLevel level) {
            level.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    npc.getX(),
                    npc.getY() + npc.getBbHeight() * .7,
                    npc.getZ(),
                    7,
                    .3,
                    .35,
                    .3,
                    .02);
        }
    }

    private CivicParticles() {}
}
