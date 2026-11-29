package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.data.SkillView;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.client.shop.SkillCategoryIcons;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.SkillsTab", remap = false)
public abstract class SkillCategoryIconsMixin {
    @Inject(method = "row", at = @At("TAIL"))
    private static void riftfall$categoryIcon(
            List<PanelWidget> out,
            @Coerce Object rawScale,
            SkillView skills,
            SkillRows.Row row,
            double y,
            boolean selected,
            CallbackInfo callback) {
        var scale = (ShopScaleAccess) rawScale;
        double textX = scale.riftfall$x(.58),
                nameY = scale.riftfall$y(y + .03),
                lineY = scale.riftfall$y(y + .135);
        for (int i = 0; i < out.size(); i++) {
            if (out.get(i) instanceof PanelWidget.Label label
                    && Math.abs(label.x() - textX) < .0001
                    && (Math.abs(label.y() - nameY) < .0001
                            || Math.abs(label.y() - lineY) < .0001)) {
                out.set(
                        i,
                        new PanelWidget.Label(
                                label.x() + scale.riftfall$x(.18),
                                label.y(),
                                label.textKey(),
                                label.arg(),
                                label.style(),
                                label.maxChars() > 18 ? label.maxChars() - 4 : label.maxChars(),
                                label.align(),
                                label.compactNumbers(),
                                label.moreArgs(),
                                label.translated(),
                                label.size()));
            }
        }
        var category = SkillCategoryIcons.category(row.id(), row.category());
        double x = scale.riftfall$x(.535),
                iy = scale.riftfall$y(y + .045),
                w = scale.riftfall$x(.16),
                h = scale.riftfall$y(.16);
        out.add(new PanelWidget.Icon(x, iy, w, h, category.token(), 0xFFFFFFFF));
        out.add(
                new PanelWidget.Tip(
                        x,
                        iy,
                        w,
                        h,
                        List.of(
                                new PanelWidget.TipLine(
                                        category.key(), List.of(), PanelWidget.Style.NORMAL))));
    }
}
