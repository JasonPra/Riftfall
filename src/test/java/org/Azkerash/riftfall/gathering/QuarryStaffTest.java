package org.Azkerash.riftfall.gathering;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class QuarryStaffTest {
    @Test
    void noMinerRetainsOneOptionalWorkerEvenAtSurplus() {
        assertEquals(1, QuarryStaff.desired(400, false, false, 2));
        assertEquals(1, QuarryStaff.desired(0, false, false, 0));
    }

    @Test
    void TimelyMinerSupplyAvoidsUnnecessaryQuarryHiring() {
        assertEquals(0, QuarryStaff.desired(200, true, true, 0));
        assertEquals(0, QuarryStaff.desired(400, true, true, 2));
        assertEquals(0, QuarryStaff.desired(40, true, false, 2));
    }

    @Test
    void shortageCrewUseSeparateHireAndLayoffThresholds() {
        assertEquals(2, QuarryStaff.desired(40, true, true, 0));
        assertEquals(2, QuarryStaff.desired(120, true, true, 2));
        assertEquals(0, QuarryStaff.desired(256, true, true, 2));
    }
}
