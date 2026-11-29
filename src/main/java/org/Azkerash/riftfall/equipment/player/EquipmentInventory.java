package org.Azkerash.riftfall.equipment.player;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class EquipmentInventory {
    /** Same item ownership as Inventory.add; weapons can enter backpack slots 9..35 only. */
    public static boolean insertBackpack(Inventory inventory, ItemStack input) {
        for (int i = 9; i < 36 && !input.isEmpty(); i++) {
            var current = inventory.getItem(i);
            if (!current.isEmpty() && ItemStack.isSameItemSameComponents(current, input)) {
                int count =
                        Math.min(input.getCount(), current.getMaxStackSize() - current.getCount());
                if (count > 0) {
                    current.grow(count);
                    input.shrink(count);
                }
            }
        }
        for (int i = 9; i < 36 && !input.isEmpty(); i++)
            { if (inventory.getItem(i).isEmpty()) {
                int count = Math.min(input.getCount(), input.getMaxStackSize());
                inventory.items.set(i, input.split(count));
            } }
        inventory.setChanged();
        return input.isEmpty();
    }

    public static boolean migrate(Player player) {
        boolean changed = false;
        for (int i = 0; i < 9; i++)
            { if (WeaponEquipment.hotbarWeapon(player.getInventory().items.get(i))) {
                var stack = player.getInventory().items.get(i);
                player.getInventory().items.set(i, ItemStack.EMPTY);
                relocate(player, stack);
                changed = true;
            } }
        if (!player.getInventory().offhand.get(0).isEmpty()) {
            var stack = player.getInventory().offhand.get(0);
            player.getInventory().offhand.set(0, ItemStack.EMPTY);
            relocate(player, stack);
            changed = true;
        }
        if (changed) { player.getInventory().setChanged(); }
        return changed;
    }

    private static void relocate(Player player, ItemStack stack) {
        if (WeaponEquipment.handEquipment(stack) && EquipmentState.available(player)) {
            int[] order =
                    (stack.getItem() instanceof net.minecraft.world.item.ShieldItem
                                    || stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING))
                            ? new int[] {1, 3, 0, 2}
                            : new int[] {0, 2, 1, 3};
            for (int slot : order)
                { if (WeaponEquipment.stack(player, slot).isEmpty()) {
                    final int index = slot;
                    top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                            .flatMap(inv -> inv.getStacksHandler(WeaponEquipment.SLOTS.get(index)))
                            .ifPresent(
                                    handler ->
                                            handler.getStacks().setStackInSlot(0, stack.split(1)));
                    if (stack.isEmpty()) { return; }
                } }
        }
        insertBackpack(player.getInventory(), stack);
        // Recover room without dropping if any utility stack can move into an empty hotbar slot.
        for (int slot = 9; slot < 36 && !stack.isEmpty(); slot++)
            { if (!WeaponEquipment.hotbarWeapon(player.getInventory().items.get(slot))) {
                for (int hotbar = 0; hotbar < 9; hotbar++)
                    { if (player.getInventory().items.get(hotbar).isEmpty()) {
                        player.getInventory()
                                .items
                                .set(hotbar, player.getInventory().items.get(slot));
                        player.getInventory().items.set(slot, ItemStack.EMPTY);
                        insertBackpack(player.getInventory(), stack);
                        break;
                    } }
            } }
        if (!stack.isEmpty()) {
            var dropped = player.drop(stack.copy(), false);
            if (dropped != null) {
                dropped.setTarget(player.getUUID());
                stack.setCount(0);
            }
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "equipment.riftfall.overflow"),
                    false);
        }
    }

    private EquipmentInventory() {}
}
