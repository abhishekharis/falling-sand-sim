package com.coolstuff.sand.core.rules;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import org.junit.jupiter.api.Test;

class SandRuleTest {
    @Test
    void sandFallsOneRowWhenBelowIsEmpty() {
        Grid grid = new Grid(3, 3);
        grid.set(1, 0, Cell.SAND);
        new SandRule().apply(grid, 1, 0);
        assertEquals(Cell.SAND, grid.get(1, 1));
        assertEquals(Cell.EMPTY, grid.get(1, 0));
    }

    @Test
    void sandSlidesDiagonallyWhenBlockedBelow() {
        Grid grid = new Grid(3, 3);
        grid.set(1, 0, Cell.SAND);
        grid.set(1, 1, Cell.STONE);
        new SandRule().apply(grid, 1, 0);
        assertTrue(grid.get(0, 1) == Cell.SAND || grid.get(2, 1) == Cell.SAND);
    }

    @Test
    void sandAtBottomEdgeDoesNotThrow() {
        Grid grid = new Grid(3, 1);
        grid.set(1, 0, Cell.SAND);
        assertDoesNotThrow(() -> new SandRule().apply(grid, 1, 0));
    }

    // In a 3x3 grid a wrapped diagonal lands on a real cell at the opposite edge: the flat index of
    // (-1, 2) is (2, 1), and the flat index of (3, 1) is (0, 2). The side tried first is random, so repeat.

    @Test
    void sandAtLeftEdgeSlidesDiagonallyInwardWithoutWrapping() {
        for (int trial = 0; trial < 50; trial++) {
            Grid grid = new Grid(3, 3);
            grid.set(0, 1, Cell.SAND);
            grid.set(0, 2, Cell.STONE);
            assertDoesNotThrow(grid::step);
            assertOnlySandAt(grid, 1, 2);
        }
    }

    @Test
    void sandAtRightEdgeSlidesDiagonallyInwardWithoutWrapping() {
        for (int trial = 0; trial < 50; trial++) {
            Grid grid = new Grid(3, 3);
            grid.set(2, 0, Cell.SAND);
            grid.set(2, 1, Cell.STONE);
            assertDoesNotThrow(grid::step);
            assertOnlySandAt(grid, 1, 1);
        }
    }

    @Test
    void sandAtEitherEdgeStaysPutWhenItsOnlyDiagonalIsBlocked() {
        for (int edgeX : new int[] {0, 2}) {
            for (int trial = 0; trial < 20; trial++) {
                Grid grid = new Grid(3, 3);
                grid.set(edgeX, 1, Cell.SAND);
                for (int x = 0; x < 3; x++) grid.set(x, 2, Cell.STONE);
                boolean moved = assertDoesNotThrow(() -> new SandRule().apply(grid, edgeX, 1));
                assertFalse(moved, "sand at x=" + edgeX + " moved");
                assertOnlySandAt(grid, edgeX, 1);
            }
        }
    }

    private static void assertOnlySandAt(Grid grid, int sandX, int sandY) {
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                if (x == sandX && y == sandY) {
                    assertEquals(Cell.SAND, grid.get(x, y), "sand expected at (" + x + "," + y + ")");
                } else {
                    assertNotEquals(Cell.SAND, grid.get(x, y), "unexpected sand at (" + x + "," + y + ")");
                }
            }
        }
    }
}
