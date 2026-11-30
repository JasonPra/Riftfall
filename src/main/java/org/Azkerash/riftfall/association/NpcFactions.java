package org.Azkerash.riftfall.association;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Stable affiliations; Church names and reputation mechanics can evolve independently. */
public final class NpcFactions {
    public static final ResourceLocation CHURCH = ResourceLocation.parse("riftfall:church");
    public static final ResourceLocation ASSOCIATION =
            ResourceLocation.parse(AssociationReputation.FACTION);

    public static ResourceLocation affiliation(Entity npc) {
        if (npc instanceof io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity) {
            return CHURCH;
        }
        return npc instanceof AssociationNpc ? ASSOCIATION : null;
    }

    private NpcFactions() {}
}
