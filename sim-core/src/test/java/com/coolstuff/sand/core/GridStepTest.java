package com.coolstuff.sand.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void smokeRisesExactlyOneRowPerTick() {
        // Upward moves land in rows the bottom-to-top scan has not reached yet, so only the
        // written-this-tick check stops the smoke from being processed again in the same tick.
        Grid grid = new Grid(1, 10);
        grid.set(0, 9, Cell.SMOKE); // default lifespan (40) outlasts the 9-row climb
        for (int tick = 1; tick <= 9; tick++) {
            grid.step();
            for (int y = 0; y < 10; y++) {
                Cell expected = y == 9 - tick ? Cell.SMOKE : Cell.EMPTY;
                assertEquals(expected, grid.get(0, y), "after tick " + tick + " at row " + y);
            }
        }
    }

    @Test
    void waterSpreadsExactlyOneCellSidewaysPerTick() {
        // The scan direction within a row and the spread direction are both random, so a sideways move
        // lands in a cell not yet scanned about half the time; repeat to cover those cases.
        for (int trial = 0; trial < 20; trial++) {
            Grid grid = new Grid(41, 2);
            for (int x = 0; x < 41; x++) grid.set(x, 1, Cell.STONE);
            grid.set(20, 0, Cell.WATER);
            int x = 20;
            for (int tick = 1; tick <= 20; tick++) {
                grid.step();
                int next = onlyWaterX(grid);
                assertEquals(1, Math.abs(next - x), "trial " + trial + " tick " + tick + ": water moved from x=" + x + " to x=" + next);
                x = next;
            }
        }
    }

    private static int onlyWaterX(Grid grid) {
        int found = -1;
        for (int x = 0; x < grid.width(); x++) {
            if (grid.get(x, 0) == Cell.WATER) {
                assertEquals(-1, found, "more than one water cell");
                found = x;
            }
        }
        assertTrue(found >= 0, "water disappeared");
        return found;
    }
}
