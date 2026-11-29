package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.compat.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.SkillDetailWidgets", remap = false)
public abstract class UnarmedSkillButtonsMixin {
    @Inject(method = "buttons", at = @At("RETURN"))
    private static void riftfall$twoRoutes(
            List<PanelWidget> out,
            @Coerce Object scale,
            SkillView skills,
            SkillRows.Row row,
            ShopView.SkillOffer offer,
            boolean shopOpen,
            long coins,
            CallbackInfo ci) {
        if (!UnarmedProficiency.ID.equals(row.id())) { return; }
        out.removeIf(
                w ->
                        w instanceof PanelWidget.Button b
                                && (b.action() instanceof PanelAction.LearnSkill
                                        || b.action() instanceof PanelAction.ToggleSkill
                                        || b.action() instanceof PanelAction.SkillShopBuy
                                        || b.action() instanceof PanelAction.TrainSkill));
        var s = (ShopScaleAccess) scale;
        int level = UnarmedProgress.level(row.level());
        boolean room = level < 100;
        long cost = UnarmedProgress.coins(level + 1);
        out.add(
                new PanelWidget.Button(
                        s.riftfall$x(2.56),
                        s.riftfall$y(2.2),
                        s.riftfall$x(.59),
                        s.riftfall$y(.12),
                        room ? "skill.riftfall.unarmed.points" : "skill.riftfall.unarmed.mastered",
                        room && skills.skillPoints() >= 1,
                        new PanelAction.LearnSkill(row.id()),
                        "",
                        PanelWidget.Button.Kind.PRIMARY));
        out.add(
                new PanelWidget.Button(
                        s.riftfall$x(3.19),
                        s.riftfall$y(2.2),
                        s.riftfall$x(.59),
                        s.riftfall$y(.12),
                        room ? "skill.riftfall.unarmed.coins" : "skill.riftfall.unarmed.mastered",
                        room && shopOpen && coins >= cost,
                        new PanelAction.SkillShopBuy(row.id().toString()),
                        Long.toString(cost),
                        PanelWidget.Button.Kind.SECONDARY));
        out.add(
                new PanelWidget.Tip(
                        s.riftfall$x(2.56),
                        s.riftfall$y(2.2),
                        s.riftfall$x(1.22),
                        s.riftfall$y(.12),
                        List.of(
                                new PanelWidget.TipLine(
                                        "skill.riftfall.unarmed.progress",
                                        List.of(Integer.toString(level)),
                                        PanelWidget.Style.NORMAL),
                                new PanelWidget.TipLine(
                                        "effect.riftfall.unarmed_proficiency",
                                        List.of(
                                                Integer.toString(level),
                                                Long.toString(
                                                        Math.round(
                                                                UnarmedProgress.speed(level)
                                                                        * 100)),
                                                Long.toString(
                                                        Math.round(
                                                                UnarmedProgress.damage(level)
                                                                        * 100))),
                                        PanelWidget.Style.GOOD),
                                new PanelWidget.TipLine(
                                        "skill.riftfall.unarmed.routes",
                                        List.of(Long.toString(cost)),
                                        PanelWidget.Style.DIM))));
    }

    @Inject(method = "trainLine", at = @At("HEAD"), cancellable = true)
    private static void riftfall$noNativePrice(
            List<?> lines, SkillRows.Row row, SkillView.Detail detail, CallbackInfo ci) {
        if (UnarmedProficiency.ID.equals(row.id())) { ci.cancel(); }
    }
}
