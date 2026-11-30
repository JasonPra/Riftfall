package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AssociationReputationTest {
    @Test
    void effortScalesMoreThanLinearlyAndReputationBonusIsBounded() {
        var small = AssociationReputation.reward(100, false, 0, 0);
        var large = AssociationReputation.reward(1000, false, 0, 0);
        assertTrue(large.coins() - 50 > (small.coins() - 50) * 10);
        var maximum =
                AssociationReputation.reward(1000, false, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertTrue(maximum.coins() <= Math.ceil(large.coins() * 1.31));
        assertEquals(maximum, AssociationReputation.reward(1000, false, 500, 100));
    }

    @Test
    void HallBenefitsParentFactionMoreWithoutChangingGuildEffort() {
        var hall = AssociationReputation.reward(4000, true, 0, 0);
        var hut = AssociationReputation.reward(4000, false, 0, 0);
        assertEquals(hall.branch(), hut.branch());
        assertTrue(hall.faction() > hut.faction());
        assertTrue(hall.branch() > AssociationReputation.reward(20, true, 0, 0).branch());
    }

    @Test
    void everyBranchHasIndependentIdentityAndStandingThresholds() {
        assertEquals(5, AssociationReputation.Branch.values().length);
        assertNotEquals(
                AssociationReputation.Branch.ARCHITECTS, AssociationReputation.Branch.FORESTRY);
        assertEquals("neutral", AssociationReputation.standing(24));
        assertEquals("recognized", AssociationReputation.standing(25));
        assertEquals("trusted", AssociationReputation.standing(75));
        assertEquals("esteemed", AssociationReputation.standing(150));
    }
}
