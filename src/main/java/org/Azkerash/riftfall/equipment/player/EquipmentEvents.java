package org.Azkerash.riftfall.equipment.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

@EventBusSubscriber(modid = "riftfall")
public final class EquipmentEvents {
    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (EquipmentState.available(p) && EquipmentInventory.migrate(p)) {
                p.containerMenu.broadcastChanges();
                EquipmentStatePayload.send(p);
                p.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable(
                                "equipment.riftfall.migrated"),
                        false);
            }
            if (p.tickCount % 20 == 0) {
                var patch = EpicFightCapabilities.getEntityPatch(p, PlayerPatch.class);
                if (patch != null && !patch.isEpicFightMode()) { patch.toEpicFightMode(true); }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void melee(LivingIncomingDamageEvent e) {
        if (e.getSource().getEntity() instanceof Player p
                && e.getSource().getDirectEntity() == p
                && !EquipmentState.ready(p)
                && (e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                        || e.getSource()
                                instanceof
                                yesman.epicfight.world.damagesource.EpicFightDamageSource))
            { e.setCanceled(true); }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            EquipmentStatePayload.send(p);
            var patch = EpicFightCapabilities.getEntityPatch(p, PlayerPatch.class);
            if (patch != null) { patch.toEpicFightMode(true); }
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { EquipmentStatePayload.send(p); }
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof Player target)
            { PacketDistributor.sendToPlayer(p, EquipmentStatePayload.of(target)); }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) {
        e.getEntity()
                .getPersistentData()
                .putBoolean(EquipmentState.UTILITY, !EquipmentState.ready(e.getOriginal()));
        e.getEntity()
                .getPersistentData()
                .putInt(EquipmentState.PAIR, EquipmentState.pair(e.getOriginal()));
    }

    private EquipmentEvents() {}
}
