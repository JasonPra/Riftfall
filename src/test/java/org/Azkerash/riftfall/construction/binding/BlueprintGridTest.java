package org.Azkerash.riftfall.construction.binding;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.junit.jupiter.api.Test;

class BlueprintGridTest {
    @Test
    void baseAnchorStaysAtTheFoundationIncludingNegativeCoordinates() {
        assertEquals(
                new BlockPos(-4, 63, -6),
                BlueprintGrid.anchor(new BoundingBox(-6, 63, -9, -1, 75, -3)));
    }

    @Test
    void clockwiseTurnKeepsTheAnchorAndMapsTheFacingOntoMinecraftsGrid() {
        var a = new BlockPos(12, 64, 20);
        var b = new BlockPos(100, 70, 200);
        assertEquals(b, BlueprintGrid.transform(a, a, b, Rotation.CLOCKWISE_90));
        assertEquals(b.south(), BlueprintGrid.transform(a.east(), a, b, Rotation.CLOCKWISE_90));
    }

    @Test
    void fourQuarterTurnsReturnEveryBlockToItsOriginalCell() {
        var a = new BlockPos(-12, -60, 4);
        var p = new BlockPos(-16, -53, 9);
        var q = p;
        for (int i = 0; i < 4; i++) q = BlueprintGrid.transform(q, a, a, Rotation.CLOCKWISE_90);
        assertEquals(p, q);
    }

    @Test
    void rotationSwapsTheFoundationDimensionsWithoutChangingHeight() {
        var b = new BoundingBox(10, 63, 10, 14, 70, 16);
        var rotated =
                BlueprintGrid.transform(
                        b,
                        BlueprintGrid.anchor(b),
                        new BlockPos(100, 63, 100),
                        Rotation.CLOCKWISE_90);
        assertEquals(7, rotated.getXSpan());
        assertEquals(5, rotated.getZSpan());
        assertEquals(8, rotated.getYSpan());
    }

    @Test
    void liftedAnglesSnapToTheNearestGridFacing() {
        assertEquals(Rotation.CLOCKWISE_90, BlueprintGrid.snap(-87));
        assertEquals(Rotation.COUNTERCLOCKWISE_90, BlueprintGrid.snap(89));
        assertEquals(Rotation.NONE, BlueprintGrid.snap(359));
        assertEquals(Rotation.CLOCKWISE_180, BlueprintGrid.snap(181));
        assertThrows(IllegalArgumentException.class, () -> BlueprintGrid.snap(Double.NaN));
    }
}
