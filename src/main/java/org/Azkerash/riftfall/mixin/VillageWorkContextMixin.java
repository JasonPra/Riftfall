package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import org.Azkerash.riftfall.construction.VillageSurface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerLevel.class)
public abstract class VillageWorkContextMixin {
    @WrapMethod(method = "tickNonPassenger")
    private void riftfall$work(Entity entity, Operation<Void> original) {
        VillageSurface.npcTick(entity, () -> original.call(entity));
    }
}
