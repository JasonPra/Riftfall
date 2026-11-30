package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;

import java.util.UUID;

class ConstructionJobQueueTest {
    @Test
    void ownWorkshopComesBeforeEveryOtherJobAndIsTheOnlyBootstrapWork() {
        var board = new CompoundTag();
        var worker = UUID.randomUUID();
        ConstructionJobQueue.enqueue(board, "other", new CompoundTag(), 9000, null, false);
        assertEquals("", ConstructionJobQueue.assign(board, worker, false));
        ConstructionJobQueue.enqueue(board, "hut", new CompoundTag(), 0, worker, true);
        assertEquals("hut", ConstructionJobQueue.assign(board, worker, false));
        assertEquals("hut", ConstructionJobQueue.assign(board, worker, true));
    }

    @Test
    void dependencyPreemptsWithoutLosingMaterialsScaffoldingProgressOrClaims() {
        var board = new CompoundTag();
        var worker = UUID.randomUUID();
        var state = new CompoundTag();
        state.putInt("Cursor", 7);
        state.putInt("Materials", 80);
        state.putString("Claimant", "player");
        state.putLongArray("Scaffold", new long[] {10, 20});
        ConstructionJobQueue.enqueue(board, "hall", state, ConstructionJobQueue.CIVIC, null, false);
        assertEquals("hall", ConstructionJobQueue.assign(board, worker, true));
        ConstructionJobQueue.enqueue(
                board, "forestry", new CompoundTag(), ConstructionJobQueue.PRODUCTION, null, false);
        assertEquals("forestry", ConstructionJobQueue.assign(board, worker, true));
        assertEquals(state, ConstructionJobQueue.state(board, "hall"));
        ConstructionJobQueue.complete(board, "forestry");
        assertEquals("hall", ConstructionJobQueue.assign(board, worker, true));
        assertEquals(state, ConstructionJobQueue.state(board, "hall"));
    }

    @Test
    void fullSiteIsSkippedAndDifferentSitesCanHaveIndependentCrews() {
        var board = new CompoundTag();
        ConstructionJobQueue.enqueue(board, "a", new CompoundTag(), 800, null, false);
        ConstructionJobQueue.enqueue(board, "b", new CompoundTag(), 300, null, false);
        for (int i = 0; i < 2; i++)
            assertEquals("a", ConstructionJobQueue.assign(board, UUID.randomUUID(), true));
        assertEquals("b", ConstructionJobQueue.assign(board, UUID.randomUUID(), true));
        assertEquals(2, ConstructionJobQueue.crew(board, "a").size());
        assertEquals(1, ConstructionJobQueue.crew(board, "b").size());
    }

    @Test
    void reenqueueAndReloadNeverResetAnExistingProject() {
        var b = new CompoundTag();
        var p = new CompoundTag();
        p.putInt("Blocks", 14);
        var owner = UUID.randomUUID();
        ConstructionJobQueue.enqueue(b, "x", p, 300, null, false);
        ConstructionJobQueue.assign(b, owner, true);
        ConstructionJobQueue.enqueue(b, "x", new CompoundTag(), 800, null, false);
        var loaded = b.copy();
        assertEquals(p, ConstructionJobQueue.state(loaded, "x"));
        assertEquals("x", ConstructionJobQueue.assigned(loaded, owner));
        assertEquals("x", ConstructionJobQueue.assign(loaded, owner, true));
    }

    @Test
    void lostWorkplaceReleasesOrdinaryJobWithoutErasingIt() {
        var b = new CompoundTag();
        var worker = UUID.randomUUID();
        ConstructionJobQueue.enqueue(b, "hall", new CompoundTag(), 300, null, false);
        ConstructionJobQueue.assign(b, worker, true);
        assertEquals("", ConstructionJobQueue.assign(b, worker, false));
        assertTrue(ConstructionJobQueue.crew(b, "hall").isEmpty());
    }

    @Test
    void queueIsIncludedInTheVillagesActualSavedData() {
        var data = new VillageConstructionData();
        var board = data.jobBoard(42);
        var worker = UUID.randomUUID();
        ConstructionJobQueue.enqueue(board, "mine", new CompoundTag(), 800, null, false);
        ConstructionJobQueue.assign(board, worker, true);
        var saved =
                data.save(new CompoundTag(), null)
                        .getCompound("Villages")
                        .getCompound("42")
                        .getCompound("ConstructionJobs");
        assertEquals("mine", ConstructionJobQueue.assigned(saved, worker));
        assertEquals(1, ConstructionJobQueue.crew(saved, "mine").size());
    }

    @Test
    void equalPriorityDoesNotMakeWorkersOscillateBetweenSites() {
        var b = new CompoundTag();
        var worker = UUID.randomUUID();
        ConstructionJobQueue.enqueue(b, "first", new CompoundTag(), 300, null, false);
        assertEquals("first", ConstructionJobQueue.assign(b, worker, true));
        ConstructionJobQueue.enqueue(b, "second", new CompoundTag(), 300, null, false);
        for (int i = 0; i < 10; i++)
            assertEquals("first", ConstructionJobQueue.assign(b, worker, true));
    }
}
