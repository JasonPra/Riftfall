package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;

class VillagePlannerTest {
    static CompoundTag descriptor(String template, String kind) {
        var tag = new CompoundTag();
        tag.putString("Template", template);
        tag.putString("Kind", kind);
        return tag;
    }

    @Test
    void existingProductionBuildingsNeedTheSamePurposeReplacement() {
        assertEquals(
                "warehouse",
                VillagePlanner.replacementKind(
                        descriptor("riftfall:village/plains/warehouse", "warehouse")));
    }

    @Test
    void vanillaForgePurposesCanBeReplacedByTheSharedWorkshop() {
        for (String name :
                new String[] {
                    "plains_weaponsmith_1",
                    "taiga_tool_smith_1",
                    "desert_armorer_1",
                    "snowy_weapon_smith_1"
                })
            assertEquals(
                    "smithing_workshop",
                    VillagePlanner.replacementKind(
                            descriptor(
                                    "minecraft:village/plains/houses/" + name, "village_house")));
    }

    @Test
    void vanillaMasonsUseTheCombinedQuarryWhileOtherWorkshopsStayUntouched() {
        assertEquals(
                "masons_quarry",
                VillagePlanner.replacementKind(
                        descriptor(
                                "minecraft:village/taiga/houses/taiga_masons_house_1",
                                "village_house")));
        assertEquals(
                "",
                VillagePlanner.replacementKind(
                        descriptor(
                                "minecraft:village/plains/houses/plains_fletcher_house_1",
                                "village_house")));
    }

    @Test
    void OrdinaryHomesAndProtectedPublicBuildingsAreNotObsoleteWorkshops() {
        for (String kind :
                new String[] {"village_house", "jailhouse", "association", "builders_hut"})
            assertEquals(
                    "",
                    VillagePlanner.replacementKind(
                            descriptor(
                                    "minecraft:village/plains/houses/plains_small_house_1", kind)));
    }

    @Test
    void unknownModStructuresDoNotInheritVanillaForgeAssumptions() {
        assertEquals(
                "",
                VillagePlanner.replacementKind(
                        descriptor(
                                "othermod:village/plains/houses/plains_weaponsmith_1",
                                "village_house")));
    }
}
