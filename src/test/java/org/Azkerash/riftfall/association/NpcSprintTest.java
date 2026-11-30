package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NpcSprintTest {
    @Test
    void routineWalkingDoesNotBecomeSprinting() {
        assertFalse(NpcSprint.choose(true, false, false, false, false));
    }

    @Test
    void fleeingAndUrgentMovementCanRun() {
        assertTrue(NpcSprint.choose(true, true, false, false, false));
        assertTrue(NpcSprint.choose(true, false, true, false, false));
    }

    @Test
    void stoppedSleepingAndExhaustedWorkersCannotRun() {
        assertFalse(NpcSprint.choose(false, true, true, false, false));
        assertFalse(NpcSprint.choose(true, true, true, true, false));
        assertFalse(NpcSprint.choose(true, true, true, false, true));
    }
}
