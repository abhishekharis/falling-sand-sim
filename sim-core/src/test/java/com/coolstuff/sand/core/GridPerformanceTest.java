package com.coolstuff.sand.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GridPerformanceTest {
    @Test
    void averageTickOnSparseGridCompletesWithinBudget() {
        Grid grid = new Grid(200, 200);
        for (int i = 0; i < 2000; i++) {
            grid.set(i % 200, (i / 200) % 200, Cell.SAND);
        }
        for (int i = 0; i < 50; i++) grid.step(); // warm-up (JIT)
        long start = System.nanoTime();
        for (int i = 0; i < 100; i++) grid.step();
        double avgMs = (System.nanoTime() - start) / 1_000_000.0 / 100;
        assertTrue(avgTickOk(avgMs), "avg tick " + avgMs + "ms, want < 16ms for 60fps");
    }

    @Test
    void cellsPlacedOutsideStepAreActivatedAndSimulated() {
        Grid grid = new Grid(5, 5);
        for (int i = 0; i < 3; i++) grid.step(); // grid goes fully idle
        grid.set(2, 0, Cell.SAND);
        for (int i = 0; i < 10; i++) grid.step();
        assertEquals(Cell.SAND, grid.get(2, 4));
    }

    @Test
    void settledStackReactivatesWhenSupportRemoved() {
        Grid grid = new Grid(1, 3);
        grid.set(0, 1, Cell.SAND);
        grid.set(0, 2, Cell.STONE);
        for (int i = 0; i < 5; i++) grid.step();
        grid.set(0, 2, Cell.EMPTY);
        for (int i = 0; i < 5; i++) grid.step();
        assertEquals(Cell.SAND, grid.get(0, 2));
    }

    @Test
    void restingBlockFallsAsOneContiguousBlockWhenSupportRemoved() {
        // A 3-wide, 4-tall sand block resting on a full-width stone shelf at row 4.
        Grid grid = new Grid(3, 12);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 3; x++) grid.set(x, y, Cell.SAND);
        }
        for (int x = 0; x < 3; x++) grid.set(x, 4, Cell.STONE);
        for (int i = 0; i < 5; i++) grid.step(); // settles and goes idle
        for (int x = 0; x < 3; x++) grid.set(x, 4, Cell.EMPTY); // remove the support
        for (int tick = 1; tick <= 8; tick++) {
            grid.step();
            // Same as a full scan: every row of the block drops together, so after `tick` ticks the block
            // occupies rows tick..tick+3 with no gaps (not a dotted s.s.s.s stream).
            for (int y = 0; y < 12; y++) {
                Cell expected = y >= tick && y < tick + 4 ? Cell.SAND : Cell.EMPTY;
                for (int x = 0; x < 3; x++) {
                    assertEquals(expected, grid.get(x, y), "after tick " + tick + " at (" + x + "," + y + ")");
                }
            }
        }
    }

    private static boolean avgTickOk(double avgMs) {
        return avgMs < 16;
    }
}
