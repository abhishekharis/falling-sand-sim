package com.coolstuff.sand.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GridStepTest {
    @Test
    void stepDoesNotProcessACellTwiceInOneTick() {
        Grid grid = new Grid(1, 3);
        grid.set(0, 0, Cell.SAND);
        grid.step();
        assertEquals(Cell.SAND, grid.get(0, 1));
        assertEquals(Cell.EMPTY, grid.get(0, 2));
    }
}
