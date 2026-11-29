package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AssociationPaletteTest {
    @Test
    void everyComplexionHasContrastingHair() {
        for (int skin = 0; skin < 6; skin++)
            { for (int hair = 0; hair < 5; hair++) {
                var look = new AssociationAppearance(false, skin, 0, hair);
                assertTrue(
                        AssociationPalette.distanceSquared(
                                        AssociationPalette.skin(look),
                                        AssociationPalette.hair(look))
                                >= 60 * 60);
            } }
    }
}
