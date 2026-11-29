package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.kubas.playersystem.panel.PanelWidget;

import org.Azkerash.riftfall.client.shop.ShopIcons;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.*;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.client.panel.PanelRenderer", remap = false)
public abstract class ShopItemRendererMixin {
    @WrapMethod(method = "drawIcons")
    private static void riftfall$drawItemIcons(
            Matrix4f pose, List<PanelWidget> widgets, Operation<Void> original) {
        original.call(pose, widgets.stream().filter(widget -> !ShopIcons.marker(widget)).toList());
        ShopIcons.render(pose, widgets);
        org.Azkerash.riftfall.client.shop.SkillCategoryRenderer.render(pose, widgets);
    }
}
