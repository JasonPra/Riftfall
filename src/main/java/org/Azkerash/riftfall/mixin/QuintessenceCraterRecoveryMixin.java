package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import org.Azkerash.riftfall.construction.MeteorRecovery;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets = "dev.kubas.quintessence.magic.weather.Craters", remap = false)
public abstract class QuintessenceCraterRecoveryMixin {
    @WrapMethod(method = "make")
    private static int riftfall$record(
            ServerLevel level, Vec3 at, RandomSource random, Operation<Integer> original) {
        return MeteorRecovery.track(level, at, () -> original.call(level, at, random));
    }
}
