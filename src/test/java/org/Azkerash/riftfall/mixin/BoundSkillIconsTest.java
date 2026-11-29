package org.Azkerash.riftfall.mixin;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.data.SkillView;
import dev.kubas.playersystem.panel.*;
import dev.kubas.playersystem.rank.RankTier;
import dev.kubas.playersystem.skill.*;

import net.minecraft.resources.ResourceLocation;

import org.Azkerash.riftfall.client.shop.SkillCategoryIcons;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.*;

class BoundSkillIconsTest {
    @ParameterizedTest
    @ValueSource(ints = {3, 9})
    void replacesOnlyOccupiedSlotsAndKeepsEmptySlots(int slots) throws Exception {
        var scale =
                new ShopScaleAccess() {
                    public double riftfall$x(double v) {
                        return v * 2;
                    }

                    public double riftfall$y(double v) {
                        return v * 3;
                    }
                };
        var bound =
                new SkillView.Entry(
                        ResourceLocation.parse("example:dash"),
                        1,
                        SkillKind.ACTIVE,
                        RankTier.SSS,
                        0,
                        20,
                        1,
                        0,
                        0,
                        1,
                        "example.dash",
                        "example.description",
                        true,
                        false,
                        false,
                        false,
                        false,
                        SkillCategory.MOBILITY,
                        true,
                        true);
        var view = new SkillView(slots, 10, 10, 1, 0, List.of(bound));
        var widgets = new ArrayList<PanelWidget>();
        double cell = Math.min(.4, (1.22 - .04 * (slots - 1)) / slots);
        for (int slot = 0; slot < slots; slot++) {
            double bx = 2.56 + slot * (cell + .04) + (cell - Math.min(cell, .17)) / 2;
            widgets.add(
                    new PanelWidget.Badge(
                            scale.riftfall$x(bx),
                            scale.riftfall$y(.66),
                            scale.riftfall$x(.17),
                            scale.riftfall$y(.17),
                            slot == 1 ? "SSS" : "",
                            -1,
                            false));
        }
        var originalEmptyFirst = widgets.get(0);
        var originalEmptyLast = widgets.get(slots - 1);
        var method =
                SkillCategoryIconsMixin.class.getDeclaredMethod(
                        "riftfall$boundIcons",
                        List.class,
                        Object.class,
                        SkillView.class,
                        SkillRows.Row.class,
                        int.class,
                        CallbackInfo.class);
        method.setAccessible(true);
        method.invoke(null, widgets, scale, view, null, 0, new CallbackInfo("slotBar", false));
        assertSame(originalEmptyFirst, widgets.get(0));
        assertSame(originalEmptyLast, widgets.get(slots - 1));
        var icon = assertInstanceOf(PanelWidget.Icon.class, widgets.get(1));
        assertEquals(
                SkillCategoryIcons.Category.MOBILITY, SkillCategoryIcons.category(icon.index()));
        assertEquals("EX", SkillCategoryIcons.grade(icon.index()));
        assertEquals(1, widgets.stream().filter(SkillCategoryIcons::marker).count());
    }
}
