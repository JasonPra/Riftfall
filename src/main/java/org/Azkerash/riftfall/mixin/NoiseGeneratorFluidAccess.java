package org.Azkerash.riftfall.mixin;

import net.minecraft.world.level.levelgen.*;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.Supplier;

@Mixin(NoiseBasedChunkGenerator.class)
public interface NoiseGeneratorFluidAccess {
    @Accessor("globalFluidPicker")
    Supplier<Aquifer.FluidPicker> riftfall$fluids();
}
