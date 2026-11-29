package org.Azkerash.riftfall.compat;

import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

public final class RollEncumbrance {
    private static final String LOAD = "RiftfallRollEquipmentWeight";

    public static boolean isRoll(Object animation) {
        return Animations.BIPED_ROLL_FORWARD != null
                        && animation == Animations.BIPED_ROLL_FORWARD.get()
                || Animations.BIPED_ROLL_BACKWARD != null
                        && animation == Animations.BIPED_ROLL_BACKWARD.get();
    }

    public static double equipmentWeight(PlayerPatch<?> player) {
        return org.Azkerash.riftfall.equipment.player.EquipmentWeight.total(player.getOriginal());
    }

    public static void begin(PlayerPatch<?> player) {
        player.getOriginal().getPersistentData().putDouble(LOAD, equipmentWeight(player));
    }

    public static RollLoad.Tier profile(PlayerPatch<?> player) {
        var data = player.getOriginal().getPersistentData();
        return RollLoad.tier(data.contains(LOAD) ? data.getDouble(LOAD) : equipmentWeight(player));
    }

    private RollEncumbrance() {}
}
