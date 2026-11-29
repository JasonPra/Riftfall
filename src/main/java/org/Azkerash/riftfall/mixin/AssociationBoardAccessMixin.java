package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.Azkerash.riftfall.association.AssociationBlocks;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

/** Retain native proximity and grade rules while recognizing the replacement wall board. */
@Pseudo
@Mixin(targets = "dev.kubas.playersystem.contract.ContractService", remap = false)
public abstract class AssociationBoardAccessMixin {
    @WrapOperation(
            method = "mayUseBoard",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean riftfall$noticeboard(
            BlockState state, Block block, Operation<Boolean> original) {
        return state.is(AssociationBlocks.NOTICEBOARD.get()) || original.call(state, block);
    }
}
