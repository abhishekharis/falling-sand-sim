package com.coolstuff.sand.core;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.rules.SandRule;
import java.util.EnumMap;
import java.util.Map;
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

    @Test
    void sandDroppedOnAWaterPoolEndsAtTheBottomWithTheWaterAboveIt() {
        Grid grid = new Grid(3, 6);
        fillRows(grid, 3, 6, Cell.WATER); // a 3-deep pool
        grid.set(1, 0, Cell.SAND);
        for (int i = 0; i < 30; i++) grid.step();
        assertEquals(Cell.SAND, grid.get(1, 5), "sand rests on the bottom");
        assertEquals(Cell.WATER, grid.get(1, 4), "water sits above the sand");
        assertEquals(Cell.WATER, grid.get(1, 3), "water sits above the sand");
        assertEquals(Map.of(Cell.SAND, 1, Cell.WATER, 9, Cell.EMPTY, 8), counts(grid));
    }

    @Test
    void sandSinksThroughOil() {
        Grid grid = new Grid(3, 6);
        fillRows(grid, 3, 6, Cell.OIL); // a 3-deep oil layer
        grid.set(1, 0, Cell.SAND);
        for (int i = 0; i < 30; i++) grid.step();
        assertEquals(Cell.SAND, grid.get(1, 5), "sand rests on the bottom");
        assertEquals(Cell.OIL, grid.get(1, 4), "oil sits above the sand");
        assertEquals(Cell.OIL, grid.get(1, 3), "oil sits above the sand");
        assertEquals(Map.of(Cell.SAND, 1, Cell.OIL, 9, Cell.EMPTY, 8), counts(grid));
    }

    @Test
    void sandSlidesDiagonallyDownIntoWater() {
        Grid grid = new Grid(3, 2);
        grid.set(1, 0, Cell.SAND);
        grid.set(0, 1, Cell.WATER);
        grid.set(1, 1, Cell.STONE);
        grid.set(2, 1, Cell.WATER);
        assertTrue(new SandRule().apply(grid, 1, 0));
        assertEquals(Cell.WATER, grid.get(1, 0), "the displaced water takes the sand's place");
        assertTrue(grid.get(0, 1) == Cell.SAND || grid.get(2, 1) == Cell.SAND);
        assertEquals(Map.of(Cell.SAND, 1, Cell.WATER, 2, Cell.STONE, 1, Cell.EMPTY, 2), counts(grid));
    }

    @Test
    void sandDoesNotDisplaceStoneFireOrSmoke() {
        for (Cell blocker : new Cell[] {Cell.STONE, Cell.FIRE, Cell.SMOKE}) {
            Grid grid = new Grid(3, 2);
            grid.set(1, 0, Cell.SAND);
            fillRows(grid, 1, 2, blocker);
            assertFalse(new SandRule().apply(grid, 1, 0), "sand moved into " + blocker);
            assertEquals(Cell.SAND, grid.get(1, 0));
        }
    }

    @Test
    void cellCountsAreConservedWhileAnInvertedStackSortsByDensity() {
        // Densest on top: sand over water over oil, with empty space underneath.
        Grid grid = new Grid(8, 12);
        fillRows(grid, 0, 3, Cell.SAND);
        fillRows(grid, 3, 6, Cell.WATER);
        fillRows(grid, 6, 9, Cell.OIL);
        Map<Cell, Integer> initial = counts(grid);
        for (int tick = 1; tick <= 100; tick++) {
            grid.step();
            assertEquals(initial, counts(grid), "cell counts after tick " + tick);
        }
        Cell[] layers = {Cell.EMPTY, Cell.OIL, Cell.WATER, Cell.SAND}; // top to bottom, 3 rows each
        for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 8; x++) {
                assertEquals(layers[y / 3], grid.get(x, y), "settled layer at (" + x + "," + y + ")");
            }
        }
    }

    private static void fillRows(Grid grid, int fromY, int toYExclusive, Cell c) {
        for (int y = fromY; y < toYExclusive; y++) {
            for (int x = 0; x < grid.width(); x++) grid.set(x, y, c);
        }
    }

    private static Map<Cell, Integer> counts(Grid grid) {
        Map<Cell, Integer> counts = new EnumMap<>(Cell.class);
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) counts.merge(grid.get(x, y), 1, Integer::sum);
        }
        return counts;
    }
}
