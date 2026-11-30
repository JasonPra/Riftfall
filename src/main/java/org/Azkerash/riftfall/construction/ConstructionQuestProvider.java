package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;

import org.Azkerash.riftfall.quest.*;

import java.util.*;

/**
 * The only ledger adapter that knows about villages, architect worksites or construction orders.
 */
public final class ConstructionQuestProvider implements QuestProviders.Provider {
    public static final ResourceLocation ID = ResourceLocation.parse("riftfall:construction");

    @Override
    public QuestProviders.Task resolve(QuestActor actor, CompoundTag locator) {
        if (!(actor.entity().level() instanceof ServerLevel current)) {
            return null;
        }
        var dimension = ResourceLocation.tryParse(locator.getString("Dimension"));
        if (dimension == null) {
            return null;
        }
        var level =
                current.getServer()
                        .getLevel(
                                ResourceKey.create(
                                        net.minecraft.core.registries.Registries.DIMENSION,
                                        dimension));
        if (level == null) {
            return null;
        }
        var r = VillageConstructionData.get(level).village(locator.getLong("Village"));
        var p = r.getCompound("Project");
        if (!locator.getString("Project").equals(p.getString("Id"))) {
            return null;
        }
        for (var tag : p.getList("Orders", Tag.TAG_COMPOUND)) {
            var order = (CompoundTag) tag;
            if (order.getString("Id").equals(locator.getString("Order"))
                    && !order.getBoolean("Done")
                    && QuestClaims.owns(order, actor.id(), actor.kind())) {
                return new QuestProviders.Task() {
                    private Mob issuer() {
                        return r.hasUUID("Architect")
                                        && level.getEntity(r.getUUID("Architect"))
                                                instanceof Mob npc
                                        && ArchitectConstruction.isArchitect(npc)
                                        && npc.isAlive()
                                ? npc
                                : null;
                    }

                    public List<QuestRequirement> requirements() {
                        return MaterialOrders.requirements(order);
                    }

                    public CompoundTag progress() {
                        return r.getCompound("Quest").getCompound("Progress");
                    }

                    public boolean canSubmit(QuestActor subject) {
                        var npc = issuer();
                        return npc != null
                                && subject.entity().level() == level
                                && npc.distanceToSqr(subject.entity()) < 64;
                    }

                    public boolean submit(QuestActor subject) {
                        var npc = issuer();
                        return canSubmit(subject)
                                && npc != null
                                && MaterialOrders.fulfillActor(npc, subject, order);
                    }

                    public boolean release(QuestActor subject) {
                        if (!QuestClaims.release(order, subject.id(), subject.kind())) {
                            return false;
                        }
                        VillageConstructionData.get(level).setDirty();
                        return true;
                    }
                };
            }
        }
        return null;
    }
}
