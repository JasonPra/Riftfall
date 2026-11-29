package org.Azkerash.riftfall.equipment.player;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

import top.theillusivec4.curios.api.CuriosApi;

import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;

import java.util.List;

/** Four real Curios-backed equipment slots; inventory storage is separate. */
public final class WeaponEquipment {
    public static final List<String> SLOTS =
            List.of(
                    "riftfall_mainhand_primary",
                    "riftfall_offhand_primary",
                    "riftfall_mainhand_secondary",
                    "riftfall_offhand_secondary");

    public static void registerValidator() {
        CuriosApi.registerCurioPredicate(
                ResourceLocation.parse("riftfall:hand_equipment"),
                result -> handEquipment(result.stack()));
    }

    public static boolean hotbarWeapon(ItemStack stack) {
        if (stack.isEmpty()) { return false; }
        var item = stack.getItem();
        if (item instanceof DiggerItem || item instanceof ShearsItem || item instanceof BrushItem)
            { return false; }
        if (item instanceof SwordItem
                || item instanceof ProjectileWeaponItem
                || item instanceof TridentItem
                || item instanceof ShieldItem
                || item instanceof MaceItem) { return true; }
        var category = EpicFightCapabilities.getItemStackCapability(stack).getWeaponCategory();
        return category != WeaponCategories.NOT_WEAPON && category != WeaponCategories.FIST;
    }

    public static boolean handEquipment(ItemStack stack) {
        return stack.is(Items.TOTEM_OF_UNDYING)
                || hotbarWeapon(stack)
                || stack.getItem() instanceof DiggerItem
                || stack.getItem() instanceof ShearsItem
                || stack.getItem() instanceof BrushItem;
    }

    public static ItemStack stack(Player player, int index) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.getStacksHandler(SLOTS.get(index)))
                .filter(handler -> handler.getStacks().getSlots() > 0)
                .map(handler -> handler.getStacks().getStackInSlot(0))
                .orElse(ItemStack.EMPTY);
    }

    public static boolean loadoutSlot(String name) {
        return SLOTS.contains(name);
    }

    private WeaponEquipment() {}
}
