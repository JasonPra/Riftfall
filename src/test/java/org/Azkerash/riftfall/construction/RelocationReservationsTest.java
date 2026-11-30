package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.junit.jupiter.api.Test;

class RelocationReservationsTest {
    @Test
    void surveyReservationsCompareHorizontalParcelsBeforeSurveyElevationIsKnown() {
        assertTrue(
                ConstructionSites.intersects(
                        new BoundingBox(100, 64, 100, 110, 80, 110),
                        new BoundingBox(105, 0, 105, 115, 12, 115)));
        assertFalse(
                ConstructionSites.intersects(
                        new BoundingBox(100, 64, 100, 110, 80, 110),
                        new BoundingBox(130, 0, 130, 140, 12, 140)));
    }

    @Test
    void inFlightBindingsReserveBothWorldSitesAndTheTransitEnvelope() {
        var root = new CompoundTag();
        var p = new CompoundTag();
        var move = new CompoundTag();
        move.put("SourceBounds", RelocationJobs.tag(new BoundingBox(100, 64, 100, 110, 80, 110)));
        move.put("TargetBounds", RelocationJobs.tag(new BoundingBox(140, 64, 140, 150, 80, 150)));
        move.put("TransitBounds", RelocationJobs.tag(new BoundingBox(90, 64, 90, 160, 200, 160)));
        move.putString("Phase", "transport");
        p.put("Relocation", move);
        p.putLong("Origin", new BlockPos(28000000, 64, 28000000).asLong());
        root.put("Project", p);
        assertTrue(
                ConstructionSites.reserved(null, root, new BoundingBox(100, 0, 100, 110, 10, 110)));
        assertTrue(
                ConstructionSites.reserved(null, root, new BoundingBox(140, 0, 140, 150, 10, 150)));
        assertTrue(
                ConstructionSites.reserved(null, root, new BoundingBox(120, 0, 120, 125, 10, 125)));
        root.remove("Project");
        assertFalse(
                ConstructionSites.reserved(null, root, new BoundingBox(120, 0, 120, 125, 10, 125)));
    }
}
