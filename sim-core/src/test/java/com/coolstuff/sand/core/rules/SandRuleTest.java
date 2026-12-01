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
}
