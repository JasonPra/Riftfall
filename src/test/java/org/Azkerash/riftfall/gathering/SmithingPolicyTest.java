package org.Azkerash.riftfall.gathering;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SmithingPolicyTest {
    @Test
    void weaponsAndArmorNeverReceiveAnAutomaticBuffer() {
        for (var role :
                new SmithingPolicy.Role[] {
                    SmithingPolicy.Role.BLACKSMITH, SmithingPolicy.Role.ARMORER
                })
            assertEquals(
                    0, SmithingPolicy.missing(role, true, 0, new SmithingPolicy.Stock(0, 0, 0, 0)));
    }

    @Test
    void standardToolsMaintainFiveAndRespectWorkAlreadyCommitted() {
        assertEquals(
                5,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.TOOLSMITH,
                        true,
                        0,
                        new SmithingPolicy.Stock(0, 0, 0, 0)));
        assertEquals(
                0,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.TOOLSMITH,
                        true,
                        0,
                        new SmithingPolicy.Stock(3, 0, 1, 1)));
        assertEquals(
                1,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.TOOLSMITH,
                        true,
                        0,
                        new SmithingPolicy.Stock(5, 1, 0, 0)));
    }

    @Test
    void rareToolsAreOnlyMadeOnRequest() {
        assertEquals(
                0,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.TOOLSMITH,
                        false,
                        0,
                        new SmithingPolicy.Stock(0, 0, 0, 0)));
        assertEquals(
                2,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.TOOLSMITH,
                        false,
                        3,
                        new SmithingPolicy.Stock(0, 0, 1, 0)));
    }

    @Test
    void bootstrapPrefersIronThenStoneThenWood() {
        assertEquals(SmithingPolicy.Material.IRON, SmithingPolicy.material(3, 9, 9, 3, true));
        assertEquals(SmithingPolicy.Material.STONE, SmithingPolicy.material(0, 3, 9, 3, true));
        assertEquals(SmithingPolicy.Material.WOOD, SmithingPolicy.material(0, 0, 3, 3, true));
        assertEquals(SmithingPolicy.Material.NONE, SmithingPolicy.material(0, 0, 0, 3, true));
    }

    @Test
    void shearsNeverBecomeImaginaryStoneOrWoodShears() {
        assertEquals(SmithingPolicy.Material.NONE, SmithingPolicy.material(0, 64, 64, 2, false));
    }

    @Test
    void stockArithmeticCannotOverflowOrDoubleCountReservedGoods() {
        assertEquals(
                0,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.TOOLSMITH,
                        true,
                        5,
                        new SmithingPolicy.Stock(Integer.MAX_VALUE, 0, Integer.MAX_VALUE, 0)));
        assertEquals(
                1,
                SmithingPolicy.missing(
                        SmithingPolicy.Role.BLACKSMITH,
                        false,
                        1,
                        new SmithingPolicy.Stock(1, 1, 0, 0)));
    }

    @Test
    void bareHandFellingIsTenTimesSlower() {
        assertEquals(480, SmithingPolicy.treeWorkTicks(4, false));
        assertEquals(48, SmithingPolicy.treeWorkTicks(4, true));
    }
}
