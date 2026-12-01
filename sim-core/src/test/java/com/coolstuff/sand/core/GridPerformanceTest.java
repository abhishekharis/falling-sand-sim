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

    private static boolean avgTickOk(double avgMs) {
        return avgMs < 16;
    }
}
