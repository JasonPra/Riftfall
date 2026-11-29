package org.Azkerash.riftfall.equipment.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import top.theillusivec4.curios.api.CuriosApi;

import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

public final class EquipmentState {
    public static final String UTILITY = "RiftfallUtilityHands", PAIR = "RiftfallWeaponPair";

    public static boolean ready(Player player) {
        return !player.getPersistentData().getBoolean(UTILITY);
    }

    public static int pair(Player player) {
        return Math.clamp(player.getPersistentData().getInt(PAIR), 0, 1);
    }

    public static int index(Player player, InteractionHand hand) {
        return pair(player) * 2 + (hand == InteractionHand.MAIN_HAND ? 0 : 1);
    }

    public static boolean available(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .map(inv -> inv.getCurios().keySet().containsAll(WeaponEquipment.SLOTS))
                .orElse(false);
    }

    public static ItemStack hand(Player player, InteractionHand hand) {
        return WeaponEquipment.stack(player, index(player, hand));
    }

    public static void setHand(Player player, InteractionHand hand, ItemStack stack) {
        CuriosApi.getCuriosInventory(player)
                .flatMap(
                        inv -> inv.getStacksHandler(WeaponEquipment.SLOTS.get(index(player, hand))))
                .filter(handler -> handler.getStacks().getSlots() > 0)
                .ifPresent(handler -> handler.getStacks().setStackInSlot(0, stack));
    }

    public static boolean busy(Player player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return !player.isAlive()
                || player.isSpectator()
                || player.isUsingItem()
                || patch != null && patch.getEntityState().inaction();
    }

    public static void toggle(ServerPlayer player) {
        if (busy(player) || !available(player)) { return; }
        player.getPersistentData().putBoolean(UTILITY, ready(player));
        player.stopUsingItem();
        EquipmentStatePayload.send(player);
        player.resetAttackStrengthTicker();
        ((EquipmentRefreshAccess) player).riftfall$refreshEquipment();
        player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable(
                        ready(player) ? "equipment.riftfall.combat" : "equipment.riftfall.utility"),
                true);
    }

    public static void next(ServerPlayer player) {
        if (busy(player) || !available(player)) { return; }
        player.getPersistentData().putInt(PAIR, 1 - pair(player));
        EquipmentStatePayload.send(player);
        player.resetAttackStrengthTicker();
        ((EquipmentRefreshAccess) player).riftfall$refreshEquipment();
        player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable(
                        "equipment.riftfall.loadout", pair(player) + 1),
                true);
    }

    private EquipmentState() {}
}
