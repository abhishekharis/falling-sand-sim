package com.coolstuff.sand.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GridDensityTest {
    @Test
    void oilFloatsAboveWaterAfterSettling() {
        Grid grid = new Grid(1, 3);
        grid.set(0, 0, Cell.WATER);
        grid.set(0, 1, Cell.OIL);
        grid.set(0, 2, Cell.EMPTY);
        for (int i = 0; i < 20; i++) grid.step();
        assertEquals(Cell.EMPTY, grid.get(0, 0));
        assertEquals(Cell.OIL, grid.get(0, 1));
        assertEquals(Cell.WATER, grid.get(0, 2));
    }
}
