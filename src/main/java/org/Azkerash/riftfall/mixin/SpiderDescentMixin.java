package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.monster.Spider;

import org.Azkerash.riftfall.ai.SpiderDescentAccess;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Spider.class)
public abstract class SpiderDescentMixin implements SpiderDescentAccess {
    @Unique private boolean riftfall$descending;

    public void riftfall$setDescending(boolean descending) {
        riftfall$descending = descending;
        if (descending) { ((Spider) (Object) this).setClimbing(false); }
    }

    public boolean riftfall$isDescending() {
        return riftfall$descending;
    }

    @ModifyVariable(method = "setClimbing", at = @At("HEAD"), argsOnly = true)
    private boolean riftfall$releaseWall(boolean climbing) {
        return climbing && !riftfall$descending;
    }
}
