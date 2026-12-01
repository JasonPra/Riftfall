package org.Azkerash.riftfall.corpse;

import static org.Azkerash.riftfall.corpse.CorpsePlacement.Form.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CorpsePlacementTest {
    @Test
    void entityBlockCarryCycleRejectsOldRepresentations() {
        var p = new CorpsePlacement(MOVING, "body-a");
        assertTrue(p.move(MOVING, "body-a", 0, SETTLED, "overworld:10,64,10"));
        assertFalse(p.matches(MOVING, "body-a", 0));
        assertTrue(p.move(SETTLED, "overworld:10,64,10", 1, CARRIED, "player-a"));
        assertFalse(p.move(SETTLED, "overworld:10,64,10", 1, CARRIED, "player-b"));
        assertTrue(p.move(CARRIED, "player-a", 2, MOVING, "body-b"));
        assertEquals(3, p.revision());
    }

    @Test
    void ownershipSurvivesSaveAndReload() {
        var p = new CorpsePlacement(SETTLED, "nether:1,50,2");
        p.move(SETTLED, "nether:1,50,2", 0, CARRIED, "player-a");
        var loaded = CorpsePlacement.load(p.save());
        assertTrue(loaded.matches(CARRIED, "player-a", 1));
        assertFalse(loaded.matches(CARRIED, "player-b", 1));
    }

    @Test
    void soldOrHarvestedBodiesCannotBeReopenedOrConsumedTwice() {
        var p = new CorpsePlacement(SETTLED, "counter");
        assertTrue(p.move(SETTLED, "counter", 0, RETIRED, "association"));
        assertFalse(p.move(RETIRED, "association", 1, MOVING, "duplicate"));
        assertFalse(CorpsePlacement.load(p.save()).matches(RETIRED, "association", 1));
    }

    @Test
    void invalidEmptyDestinationsLeaveTheCorpseUntouched() {
        var p = new CorpsePlacement(MOVING, "body");
        assertFalse(p.move(MOVING, "body", 0, SETTLED, ""));
        assertTrue(p.matches(MOVING, "body", 0));
    }
}
