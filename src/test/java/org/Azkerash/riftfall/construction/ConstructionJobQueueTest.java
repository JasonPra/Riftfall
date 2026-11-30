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

    @Test
    void aFinishedWorkshopChainCanBecomeAnOrdinaryJobWithoutKeepingBootstrapPriority() {
        var board = new CompoundTag();
        var owner = UUID.randomUUID();
        var state = new CompoundTag();
        state.putInt("Progress", 17);
        ConstructionJobQueue.enqueue(board, "chain", state, 10000, owner, true);
        assertEquals("chain", ConstructionJobQueue.assign(board, owner, false));
        ConstructionJobQueue.configure(board, "chain", ConstructionJobQueue.CIVIC, null, false);
        ConstructionJobQueue.enqueue(
                board,
                "materials",
                new CompoundTag(),
                ConstructionJobQueue.PRODUCTION,
                null,
                false);
        assertEquals("materials", ConstructionJobQueue.assign(board, owner, true));
        assertEquals(17, ConstructionJobQueue.state(board, "chain").getInt("Progress"));
    }

    @Test
    void villageSharedDataIsStoredOnceWhileEverySiteRetainsItsOwnDomainState() {
        var data = new VillageConstructionData();
        var root = data.village(42);
        var buildings = new CompoundTag();
        buildings.putString("hall", "built");
        root.put("Buildings", buildings);
        var state = new CompoundTag();
        state.put("Buildings", buildings);
        state.putInt("Progress", 23);
        state.putString("Receipt", "claimed");
        ConstructionJobQueue.enqueue(data.jobBoard(42), "site", state, 300, null, false);
        var saved = data.save(new CompoundTag(), null).getCompound("Villages").getCompound("42");
        assertEquals("built", saved.getCompound("Buildings").getString("hall"));
        var site = ConstructionJobQueue.state(saved.getCompound("ConstructionJobs"), "site");
        assertFalse(site.contains("Buildings"));
        assertEquals(23, site.getInt("Progress"));
        assertEquals("claimed", site.getString("Receipt"));
    }

    @Test
    void archivedOrdersShareCanonicalContributionsAfterSaveAndReload() {
        var data = new VillageConstructionData();
        var root = data.village(42);
        var quest = new CompoundTag();
        quest.putString("Id", "original-contract");
        quest.putInt("Delivered", 12);
        var active = new CompoundTag();
        active.put("Quest", quest);
        ConstructionSites.bindQuest(root, active);
        var archive = new CompoundTag();
        archive.putString("QuestId", "original-contract");
        archive.put("Project", new CompoundTag());
        ConstructionSites.shared(root, "ContractArchives").put("original-site", archive);
        ConstructionSites.bindQuest(root, archive);
        archive.getCompound("Quest").putInt("Delivered", 23);
        assertEquals(23, active.getCompound("Quest").getInt("Delivered"));
        var saved =
                data.save(new CompoundTag(), null).getCompound("Villages").getCompound("42").copy();
        var restored = saved.getCompound("ContractArchives").getCompound("original-site");
        assertFalse(restored.contains("Quest"));
        ConstructionSites.bindQuest(saved, restored);
        assertEquals(23, restored.getCompound("Quest").getInt("Delivered"));
    }

    @Test
    void aNewQuestInAnExistingSiteReplacesThePreviousQuestReference() {
        var root = new CompoundTag();
        var state = new CompoundTag();
        var first = new CompoundTag();
        first.putString("Id", "first");
        state.put("Quest", first);
        ConstructionSites.bindQuest(root, state);
        var next = new CompoundTag();
        next.putString("Id", "next");
        state.put("Quest", next);
        ConstructionSites.bindQuest(root, state);
        assertEquals("next", state.getString("QuestId"));
        assertEquals("next", state.getCompound("Quest").getString("Id"));
        assertTrue(root.getCompound("QuestLedgers").contains("first"));
    }
}
