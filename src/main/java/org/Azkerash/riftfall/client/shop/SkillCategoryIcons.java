package org.Azkerash.riftfall.client.shop;

import dev.kubas.playersystem.panel.PanelWidget;
import dev.kubas.playersystem.rank.RankTier;
import dev.kubas.playersystem.skill.SkillCategory;

import net.minecraft.resources.ResourceLocation;

/** Visual categories preserve the upstream classification; synthesis denotes skill crafting. */
public final class SkillCategoryIcons {
    public enum Category {
        COMBAT,
        DEFENSE,
        VITALITY,
        MOBILITY,
        GATHERING,
        ENVIRONMENT,
        MAGIC,
        SYSTEM,
        SPECIAL,
        CRAFTING;

        public String key() {
            return "skill.riftfall.category." + name().toLowerCase(java.util.Locale.ROOT);
        }

        public int token() {
            return SkillCategoryIcons.token(this, RankTier.H, false);
        }
    }

    public static Category category(ResourceLocation skill, SkillCategory category) {
        if (ResourceLocation.parse("player_system:skill_synthesis").equals(skill)) {
            return Category.CRAFTING;
        }
        return switch (category) {
            case ATTACK -> Category.COMBAT;
            case DEFENSE -> Category.DEFENSE;
            case VITALITY -> Category.VITALITY;
            case MOBILITY -> Category.MOBILITY;
            case GATHERING -> Category.GATHERING;
            case ENVIRONMENT -> Category.ENVIRONMENT;
            case MANA -> Category.MAGIC;
            case SYSTEM -> Category.SYSTEM;
            case SPECIAL -> Category.SPECIAL;
        };
    }

    private static final int GRADES = RankTier.values().length + 1;

    public static int token(Category category, RankTier grade, boolean exalted) {
        return -100 - category.ordinal() * GRADES - (exalted ? GRADES - 1 : grade.ordinal());
    }

    public static boolean marker(PanelWidget widget) {
        return widget instanceof PanelWidget.Icon icon
                && icon.index() <= -100
                && icon.index() > -100 - Category.values().length * GRADES;
    }

    public static Category category(int token) {
        return Category.values()[(-100 - token) / GRADES];
    }

    public static String grade(int token) {
        int grade = (-100 - token) % GRADES;
        return grade == GRADES - 1 ? "EX" : RankTier.values()[grade].name();
    }

    private SkillCategoryIcons() {}
}
