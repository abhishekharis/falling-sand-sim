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

    @Test
    void constructorRejectsDimensionsBelowOne() {
        assertThrows(IllegalArgumentException.class, () -> new Grid(0, 5));
        assertThrows(IllegalArgumentException.class, () -> new Grid(5, 0));
        assertThrows(IllegalArgumentException.class, () -> new Grid(-1, 5));
        assertThrows(IllegalArgumentException.class, () -> new Grid(5, -1));
    }

    @Test
    void constructorRejectsDimensionsWhoseCellCountOverflows() {
        // 65536 * 65537 wraps to 65536 in int arithmetic, which would silently build a tiny grid.
        assertThrows(IllegalArgumentException.class, () -> new Grid(65_536, 65_537));
        // MAX_VALUE * 2 wraps to a negative array size.
        assertThrows(IllegalArgumentException.class, () -> new Grid(Integer.MAX_VALUE, 2));
    }
}
