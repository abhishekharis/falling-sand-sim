package com.coolstuff.sand.core.rules;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import org.junit.jupiter.api.Test;

class WaterRuleTest {
    @Test
    void waterFallsWhenBelowIsEmpty() {
        Grid grid = new Grid(3, 3);
        grid.set(1, 0, Cell.WATER);
        new WaterRule().apply(grid, 1, 0);
        assertEquals(Cell.WATER, grid.get(1, 1));
    }

    @Test
    void waterSpreadsHorizontallyWhenFullyBlocked() {
        Grid grid = new Grid(3, 2);
        grid.set(1, 0, Cell.WATER);
        grid.set(0, 1, Cell.STONE);
        grid.set(1, 1, Cell.STONE);
        grid.set(2, 1, Cell.STONE);
        new WaterRule().apply(grid, 1, 0);
        assertTrue(grid.get(0, 0) == Cell.WATER || grid.get(2, 0) == Cell.WATER);
    }

    @Test
    void waterSinksIntoOilBelow() {
        Grid grid = new Grid(1, 2);
        grid.set(0, 0, Cell.WATER);
        grid.set(0, 1, Cell.OIL);
        assertTrue(new WaterRule().apply(grid, 0, 0));
        assertEquals(Cell.OIL, grid.get(0, 0));
        assertEquals(Cell.WATER, grid.get(0, 1));
    }

    @Test
    void waterSpreadsSidewaysOnlyIntoEmpty() {
        Grid grid = new Grid(3, 2);
        grid.set(0, 0, Cell.OIL);
        grid.set(1, 0, Cell.WATER);
        grid.set(2, 0, Cell.OIL);
        grid.set(0, 1, Cell.STONE);
        grid.set(1, 1, Cell.STONE);
        grid.set(2, 1, Cell.STONE);
        assertFalse(new WaterRule().apply(grid, 1, 0));
        assertEquals(Cell.WATER, grid.get(1, 0));
        assertEquals(Cell.OIL, grid.get(0, 0));
        assertEquals(Cell.OIL, grid.get(2, 0));
    }
}
