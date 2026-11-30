package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

import org.junit.jupiter.api.Test;

import java.util.List;

class ConstructionAccessTest {
    @Test
    void rejectsAShortcutThatDropsOffTheWorkingDeck() {
        var path =
                new Path(
                        List.of(new Node(0, 6, 0), new Node(1, 3, 0)), new BlockPos(1, 3, 0), true);
        assertFalse(ConstructionAccess.safe(path));
    }

    @Test
    void acceptsAnActualSteppedDescent() {
        var path =
                new Path(
                        List.of(
                                new Node(0, 6, 0),
                                new Node(1, 5, 0),
                                new Node(2, 4, 0),
                                new Node(3, 3, 0)),
                        new BlockPos(3, 3, 0),
                        true);
        assertTrue(ConstructionAccess.safe(path));
    }

    @Test
    void anIncompletePathCannotAuthorizeWorkAtItsDestination() {
        assertFalse(ConstructionAccess.safe(null));
        assertFalse(
                ConstructionAccess.safe(
                        new Path(List.of(new Node(0, 0, 0)), new BlockPos(5, 0, 0), false)));
    }
}
