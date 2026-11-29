package org.Azkerash.riftfall.client.shop;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.panel.PanelWidget;
import dev.kubas.playersystem.skill.SkillCategory;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.*;

class SkillCategoryIconsTest {
    @Test
    void categoriesHaveDistinctIconsWithoutCollidingWithShopPreviewsOrNativeIcons() {
        var tokens = new HashSet<Integer>();
        for (var category : SkillCategory.values()) {
            var visual =
                    SkillCategoryIcons.category(ResourceLocation.parse("example:skill"), category);
            assertTrue(tokens.add(visual.token()));
            assertTrue(
                    SkillCategoryIcons.marker(
                            new PanelWidget.Icon(0, 0, 1, 1, visual.token(), -1)));
        }
        var craft =
                SkillCategoryIcons.category(
                        ResourceLocation.parse("player_system:skill_synthesis"),
                        SkillCategory.SYSTEM);
        assertEquals(SkillCategoryIcons.Category.CRAFTING, craft);
        assertTrue(tokens.add(craft.token()));
        assertFalse(SkillCategoryIcons.marker(new PanelWidget.Icon(0, 0, 1, 1, -1024, -1)));
        assertFalse(SkillCategoryIcons.marker(new PanelWidget.Icon(0, 0, 1, 1, 0, -1)));
        assertEquals(
                SkillCategoryIcons.Category.SYSTEM,
                SkillCategoryIcons.category(
                        ResourceLocation.parse("riftfall:expanded_shop_1"), SkillCategory.SYSTEM));
        assertEquals(
                SkillCategoryIcons.Category.GATHERING,
                SkillCategoryIcons.category(
                        ResourceLocation.parse("player_system:master_craftsman"),
                        SkillCategory.GATHERING));
    }

    @Test
    void combinedIconsRetainEveryGradeAndExaltedStatus() {
        var tokens = new HashSet<Integer>();
        for (var category : SkillCategoryIcons.Category.values()) {
            for (var grade : dev.kubas.playersystem.rank.RankTier.values()) {
                int token = SkillCategoryIcons.token(category, grade, false);
                assertTrue(tokens.add(token));
                assertEquals(category, SkillCategoryIcons.category(token));
                assertEquals(grade.name(), SkillCategoryIcons.grade(token));
                assertTrue(SkillCategoryIcons.marker(new PanelWidget.Icon(0, 0, 1, 1, token, -1)));
            }
            int exalted =
                    SkillCategoryIcons.token(
                            category, dev.kubas.playersystem.rank.RankTier.SSS, true);
            assertTrue(tokens.add(exalted));
            assertEquals("EX", SkillCategoryIcons.grade(exalted));
            assertEquals(category, SkillCategoryIcons.category(exalted));
        }
        assertEquals(120, tokens.size());
    }
}
