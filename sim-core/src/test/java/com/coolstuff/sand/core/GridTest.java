package com.coolstuff.sand.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GridTest {

    @Test
    void setThenGetReturnsSameCell() {
        Grid grid = new Grid(10, 10);
        grid.set(3, 4, Cell.SAND);
        assertEquals(Cell.SAND, grid.get(3, 4));
    }

    @Test
    void newGridIsAllEmpty() {
        Grid grid = new Grid(5, 5);
        assertEquals(Cell.EMPTY, grid.get(2, 2));
    }

    @Test
    void getOutOfBoundsThrows() {
        Grid grid = new Grid(5, 5);
        assertThrows(IndexOutOfBoundsException.class, () -> grid.get(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.get(5, 0));
    }
}
