package org.Azkerash.riftfall.association;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Migrate only tagged Association placeholders; unrelated village inhabitants are untouched. */
@EventBusSubscriber(modid = "riftfall")
public final class AssociationResidents {
    @SubscribeEvent
    public static void migrate(EntityJoinLevelEvent event) {
        var old = event.getEntity();
        if (event.isCanceled()
                || !(event.getLevel() instanceof ServerLevel level)
                || !(old instanceof Mob mob)
                || old.getType() != EntityType.VILLAGER && old.getType() != EntityType.IRON_GOLEM)
            { return; }
        if (!old.getTags().contains("riftfall.association_resident")
                && !old.getTags().contains("player_system.outpost")) { return; }
        var npc = AssociationEntities.STAFF.get().create(level);
        if (npc == null) { return; }
        npc.setUUID(old.getUUID());
        npc.setAppearance(AssociationAppearance.seeded(old.getUUID().hashCode()));
        npc.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        npc.getPersistentData().merge(old.getPersistentData());
        old.getTags().forEach(npc::addTag);
        npc.setRole(
                old.getType() == EntityType.IRON_GOLEM
                        ? AssociationNpc.Role.GUARD
                        : AssociationNpc.Role.QUARTERMASTER);
        npc.setHome(old.blockPosition());
        if (old.hasCustomName()) { npc.setCustomName(old.getCustomName()); }
        npc.setHealth(npc.getMaxHealth() * mob.getHealth() / mob.getMaxHealth());
        if (level.addFreshEntity(npc)) { event.setCanceled(true); }
    }

    private AssociationResidents() {}
}
