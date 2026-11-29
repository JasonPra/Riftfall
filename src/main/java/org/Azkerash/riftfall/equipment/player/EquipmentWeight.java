package org.Azkerash.riftfall.equipment.player;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/** Equipped objects only. Neither main inventory nor selected hotbar item is inspected. */
public final class EquipmentWeight {
    private static final ThreadLocal<Boolean> COMPUTING = ThreadLocal.withInitial(() -> false);

    public static double total(Player player) {
        if (COMPUTING.get()) { return 0; }
        COMPUTING.set(true);
        try {
            var patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
            double weight = 0;
            for (var slot :
                    new EquipmentSlot[] {
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET
                    }) { weight += item(player.getItemBySlot(slot), slot, patch, false); }
            for (int i = 0; i < 4; i++)
                { weight +=
                        item(
                                WeaponEquipment.stack(player, i),
                                i % 2 == 0 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND,
                                patch,
                                true); }
            var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
            if (inventory != null)
                { for (var entry : inventory.getCurios().entrySet()) {
                    if (WeaponEquipment.loadoutSlot(entry.getKey())) { continue; }
                    var stacks = entry.getValue().getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        var context = new SlotContext(entry.getKey(), player, i, false, true);
                        var mods =
                                CuriosApi.getAttributeModifiers(
                                        context,
                                        CuriosApi.getSlotId(context),
                                        stacks.getStackInSlot(i));
                        weight += value(mods.get(EpicFightAttributes.WEIGHT));
                    }
                } }
            return Math.max(0, weight);
        } finally {
            COMPUTING.set(false);
        }
    }

    public static double item(
            ItemStack stack, EquipmentSlot slot, PlayerPatch<?> patch, boolean hand) {
        if (stack.isEmpty()) { return 0; }
        var modifiers =
                new java.util.ArrayList<>(
                        CapabilityItem.getAttributeModifiersAsWeapon(
                                EpicFightAttributes.WEIGHT, slot, stack, patch));
        var capability = EpicFightCapabilities.getItemStackCapability(stack);
        if (capability instanceof yesman.epicfight.world.capabilities.item.ArmorCapability armor)
            { modifiers.addAll(armor.getAttributeModifiersForArmor().get(EpicFightAttributes.WEIGHT)); }
        double declared = value(modifiers);
        if (declared > 0 || !hand) { return Math.max(0, declared); }
        var category = EpicFightCapabilities.getItemStackCapability(stack).getWeaponCategory();
        if (category == CapabilityItem.WeaponCategories.GREATSWORD) { return 12; }
        if (category == CapabilityItem.WeaponCategories.TACHI
                || category == CapabilityItem.WeaponCategories.SPEAR) { return 9; }
        if (category == CapabilityItem.WeaponCategories.LONGSWORD) { return 8; }
        if (category == CapabilityItem.WeaponCategories.DAGGER) { return 2; }
        if (stack.getItem() instanceof ShieldItem) { return 8; }
        if (stack.is(Items.TOTEM_OF_UNDYING)) { return 2; }
        if (stack.getItem() instanceof BowItem) { return 5; }
        if (stack.getItem() instanceof CrossbowItem) { return 7; }
        if (stack.getItem() instanceof TridentItem) { return 8; }
        if (stack.getItem() instanceof AxeItem) { return 7; }
        if (stack.getItem() instanceof ShovelItem || stack.getItem() instanceof HoeItem) { return 4; }
        return WeaponEquipment.handEquipment(stack) ? 6 : 0;
    }

    private static double value(java.util.Collection<AttributeModifier> modifiers) {
        var attribute = new AttributeInstance(EpicFightAttributes.WEIGHT, unused -> {});
        attribute.setBaseValue(0);
        for (var modifier : modifiers)
            { if (!attribute.hasModifier(modifier.id())) { attribute.addTransientModifier(modifier); } }
        return attribute.getValue();
    }

    private EquipmentWeight() {}
}
