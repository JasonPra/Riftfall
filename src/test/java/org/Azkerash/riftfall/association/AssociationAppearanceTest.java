package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AssociationAppearanceTest {
    @Test
    void everySupportedAppearanceSurvivesPacking() {
        for (boolean female : new boolean[] {false, true})
            { for (int skin = 0; skin < 6; skin++)
                { for (int eye = 0; eye < 6; eye++)
                    { for (int hair = 0; hair < 5; hair++) {
                        var appearance = new AssociationAppearance(female, skin, eye, hair);
                        assertEquals(appearance, AssociationAppearance.unpack(appearance.packed()));
                    } } } }
    }

    @Test
    void legacyAppearanceIsStableAndVaried() {
        var looks = new java.util.HashSet<AssociationAppearance>();
        for (int i = 0; i < 200; i++) {
            assertEquals(AssociationAppearance.seeded(i), AssociationAppearance.seeded(i));
            looks.add(AssociationAppearance.seeded(i));
        }
        assertTrue(looks.size() > 100);
        assertTrue(looks.stream().anyMatch(AssociationAppearance::female));
        assertTrue(looks.stream().anyMatch(a -> !a.female()));
    }

    @Test
    void invalidSavedCosmeticValuesStayInRange() {
        var appearance = AssociationAppearance.unpack(-1);
        assertTrue(appearance.skin() < 6 && appearance.eyes() < 6 && appearance.hair() < 5);
    }
}
