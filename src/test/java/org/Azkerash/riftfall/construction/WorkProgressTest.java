package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;

import java.util.BitSet;

class WorkProgressTest {
    @Test
    void migratesOnlyTheCompletedLegacyPrefix() {
        var project = new CompoundTag();
        project.putInt("Cursor", 5);
        var done = WorkProgress.done(project);
        assertEquals(5, done.cardinality());
        assertTrue(done.get(4));
        assertFalse(done.get(5));
    }

    @Test
    void sparseCrewProgressSurvivesReloadWithoutRepeatingCompletedWork() {
        var project = new CompoundTag();
        var bits = new BitSet();
        bits.set(0);
        bits.set(2);
        bits.set(7);
        project.putInt("Cursor", 1);
        project.putLongArray("WorkDone", bits.toLongArray());
        assertEquals(bits, WorkProgress.done(project.copy()));
        assertFalse(WorkProgress.done(project).get(1));
    }
}
