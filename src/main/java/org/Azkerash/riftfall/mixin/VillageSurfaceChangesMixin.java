package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.Azkerash.riftfall.construction.VillageSurface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Level.class)
public abstract class VillageSurfaceChangesMixin {
    @WrapMethod(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z")
    private boolean riftfall$surface(
            BlockPos pos, BlockState state, int flags, int recursion, Operation<Boolean> original) {
        var change =
                (Object) this instanceof ServerLevel level
                        ? VillageSurface.before(level, pos)
                        : null;
        boolean result = original.call(pos, state, flags, recursion);
        if (result) VillageSurface.changed(change);
        return result;
    }
}
