package org.Azkerash.riftfall.client.shop;

import dev.kubas.playersystem.panel.PanelWidget;
import dev.kubas.playersystem.skill.SkillCategory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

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
            return -100 - ordinal();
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

    public static boolean marker(PanelWidget widget) {
        return widget instanceof PanelWidget.Icon icon
                && icon.index() <= -100
                && icon.index() > -100 - Category.values().length;
    }

    public static ItemStack stack(int token) {
        int index = -100 - token;
        if (index < 0 || index >= Category.values().length) {
            return ItemStack.EMPTY;
        }
        Item item =
                switch (Category.values()[index]) {
                    case COMBAT -> Items.IRON_SWORD;
                    case DEFENSE -> Items.SHIELD;
                    case VITALITY -> Items.APPLE;
                    case MOBILITY -> Items.FEATHER;
                    case GATHERING -> Items.IRON_PICKAXE;
                    case ENVIRONMENT -> Items.OAK_SAPLING;
                    case MAGIC -> Items.LAPIS_LAZULI;
                    case SYSTEM -> Items.COMPARATOR;
                    case SPECIAL -> Items.ENDER_EYE;
                    case CRAFTING -> Items.CRAFTING_TABLE;
                };
        return new ItemStack(item);
    }

    private SkillCategoryIcons() {}
}
