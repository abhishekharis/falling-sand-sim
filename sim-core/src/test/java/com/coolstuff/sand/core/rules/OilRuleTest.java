package com.coolstuff.sand.core.rules;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import org.junit.jupiter.api.Test;

class OilRuleTest {
    @Test
    void oilSwapsUpwardThroughWaterAbove() {
        Grid grid = new Grid(1, 2);
        grid.set(0, 0, Cell.WATER);
        grid.set(0, 1, Cell.OIL);
        new OilRule().apply(grid, 0, 1);
        assertEquals(Cell.OIL, grid.get(0, 0));
        assertEquals(Cell.WATER, grid.get(0, 1));
    }
}
