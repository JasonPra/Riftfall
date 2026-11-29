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
        // Replace only this row's framed rarity badge; the header and other rows retain theirs.
        int color = 0xFFE6EEF5;
        for (int i = out.size() - 1; i >= 0; i--) {
            if (out.get(i) instanceof PanelWidget.Badge badge
                    && Math.abs(badge.x() - scale.riftfall$x(.32)) < .0001
                    && Math.abs(badge.y() - scale.riftfall$y(y + .045)) < .0001) {
                color = badge.argb();
                out.remove(i);
                break;
            }
        }
        var category = SkillCategoryIcons.category(row.id(), row.category());
        int token = SkillCategoryIcons.token(category, row.rarity(), row.exalted());
        double x = scale.riftfall$x(.32),
                iy = scale.riftfall$y(y + .0125),
                w = scale.riftfall$x(.23),
                h = scale.riftfall$y(.23);
        out.add(new PanelWidget.Icon(x, iy, w, h, token, color));
        out.add(
                new PanelWidget.Tip(
                        x,
                        iy,
                        w,
                        h,
                        List.of(
                                new PanelWidget.TipLine(
                                        category.key(), List.of(), PanelWidget.Style.NORMAL),
                                new PanelWidget.TipLine(
                                        "skill.riftfall.category.grade",
                                        List.of(SkillCategoryIcons.grade(token)),
                                        PanelWidget.Style.REWARD))));
    }
}
