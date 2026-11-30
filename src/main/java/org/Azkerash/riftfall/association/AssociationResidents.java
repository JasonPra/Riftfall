package org.Azkerash.riftfall.association;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Replace Association placeholders and ordinary villagers with their own humanoid NPC entities. */
@EventBusSubscriber(modid = "riftfall")
public final class AssociationResidents {
    @SubscribeEvent
    public static void migrate(EntityJoinLevelEvent event) {
        var old = event.getEntity();
        if (!event.isCanceled()
                && event.getLevel() instanceof ServerLevel priestLevel
                && old
                        instanceof
                        io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity
                && !(old instanceof ChurchPriest)) {
            var priest = AssociationEntities.PRIEST.get().create(priestLevel);
            if (priest != null) {
                var saved = new net.minecraft.nbt.CompoundTag();
                old.saveWithoutId(saved);
                priest.load(saved);
                var source =
                        (io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity) old;
                priest.setVillagerData(source.getVillagerData());
                priest.setSupportTarget(source.getSupportTarget());
                priest.setTarget(source.getTarget());
                priest.setLastRestockCheckDayTime(source.getLastRestockCheckDayTime());
                ((org.Azkerash.riftfall.mixin.PriestStateAccess) (Object) priest)
                        .riftfall$lookingForHome(
                                ((org.Azkerash.riftfall.mixin.PriestStateAccess) source)
                                        .riftfall$lookingForHome());
                if (priestLevel.addFreshEntity(priest)) {
                    event.setCanceled(true);
                }
            }
            return;
        }
        if (event.isCanceled()
                || !(event.getLevel() instanceof ServerLevel level)
                || !(old instanceof Mob mob)
                || old.getType() != EntityType.VILLAGER
                        && old.getType() != EntityType.IRON_GOLEM
                        && old.getType() != EntityType.WANDERING_TRADER) {
            return;
        }
        if (old.getType() == EntityType.WANDERING_TRADER) {
            var merchant = AssociationEntities.MERCHANT.get().create(level);
            if (merchant != null) {
                var saved = new net.minecraft.nbt.CompoundTag();
                old.saveWithoutId(saved);
                merchant.load(saved);
                if (level.addFreshEntity(merchant)) {
                    event.setCanceled(true);
                }
            }
            return;
        }
        if (!old.getTags().contains("riftfall.association_resident")
                && !old.getTags().contains("player_system.outpost")) {
            if (old.getType() == EntityType.VILLAGER) {
                var resident = AssociationEntities.RESIDENT.get().create(level);
                if (resident != null) {
                    var saved = new net.minecraft.nbt.CompoundTag();
                    old.saveWithoutId(saved);
                    resident.load(saved);
                    if (level.addFreshEntity(resident)) {
                        event.setCanceled(true);
                    }
                }
            }
            return;
        }
        var npc = AssociationEntities.STAFF.get().create(level);
        if (npc == null) {
            return;
        }
        npc.setUUID(old.getUUID());
        npc.setAppearance(
                RegionalAppearance.at(level, old.blockPosition(), old.getUUID().hashCode()));
        npc.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        npc.getPersistentData().merge(old.getPersistentData());
        old.getTags().forEach(npc::addTag);
        npc.setRole(
                old.getType() == EntityType.IRON_GOLEM
                        ? AssociationNpc.Role.GUARD
                        : AssociationNpc.Role.QUARTERMASTER);
        npc.setHome(old.blockPosition());
        if (old.hasCustomName()) {
            npc.setCustomName(old.getCustomName());
        }
        npc.setHealth(npc.getMaxHealth() * mob.getHealth() / mob.getMaxHealth());
        if (level.addFreshEntity(npc)) {
            event.setCanceled(true);
        }
    }

    private AssociationResidents() {}
}
