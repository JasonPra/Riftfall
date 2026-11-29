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

    @Inject(method = "slotBar", at = @At("RETURN"))
    private static void riftfall$boundIcons(
            List<PanelWidget> out,
            @Coerce Object rawScale,
            SkillView skills,
            SkillRows.Row selected,
            int page,
            CallbackInfo callback) {
        var scale = (ShopScaleAccess) rawScale;
        int slots = skills.slotCount();
        if (slots <= 0) {
            return;
        }
        double cell = Math.min(.4, (1.22 - .04 * (slots - 1)) / slots);
        for (var bound : skills.owned()) {
            if (bound.slot() < 0 || bound.slot() >= slots) {
                continue;
            }
            double size = Math.min(cell, .17);
            double bx = 2.56 + bound.slot() * (cell + .04) + (cell - size) / 2;
            for (int i = out.size() - 1; i >= 0; i--) {
                if (out.get(i) instanceof PanelWidget.Badge badge
                        && Math.abs(badge.x() - scale.riftfall$x(bx)) < .0001
                        && Math.abs(badge.y() - scale.riftfall$y(.66)) < .0001) {
                    var category = SkillCategoryIcons.category(bound.id(), bound.category());
                    int token = SkillCategoryIcons.token(category, bound.rarity(), bound.exalted());
                    out.set(
                            i,
                            new PanelWidget.Icon(
                                    badge.x(),
                                    badge.y(),
                                    badge.w(),
                                    badge.h(),
                                    token,
                                    badge.argb()));
                    out.add(
                            new PanelWidget.Tip(
                                    badge.x(),
                                    badge.y(),
                                    badge.w(),
                                    badge.h(),
                                    List.of(
                                            new PanelWidget.TipLine(
                                                    bound.nameKey(),
                                                    List.of(),
                                                    PanelWidget.Style.NORMAL),
                                            new PanelWidget.TipLine(
                                                    category.key(),
                                                    List.of(),
                                                    PanelWidget.Style.DIM))));
                    break;
                }
            }
        }
    }
}
