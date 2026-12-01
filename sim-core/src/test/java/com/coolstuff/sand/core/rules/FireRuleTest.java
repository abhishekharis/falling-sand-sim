package com.coolstuff.sand.core.rules;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import org.junit.jupiter.api.Test;

class FireRuleTest {
    @Test
    void fireConvertsToSmokeWhenFuelExhausted() {
        Grid grid = new Grid(1, 1);
        grid.set(0, 0, Cell.FIRE);
        grid.setFuel(0, 0, 1);
        new FireRule().apply(grid, 0, 0);
        assertEquals(Cell.SMOKE, grid.get(0, 0));
    }

    @Test
    void smokeRisesWhenCellAboveIsEmpty() {
        Grid grid = new Grid(1, 2);
        grid.set(0, 1, Cell.SMOKE);
        grid.setFuel(0, 1, 5);
        new SmokeRule().apply(grid, 0, 1);
        assertEquals(Cell.SMOKE, grid.get(0, 0));
    }

    @Test
    void smokeDissipatesWhenLifespanExhausted() {
        Grid grid = new Grid(1, 1);
        grid.set(0, 0, Cell.SMOKE);
        grid.setFuel(0, 0, 1);
        new SmokeRule().apply(grid, 0, 0);
        assertEquals(Cell.EMPTY, grid.get(0, 0));
    }

    @Test
    void risingSmokeKeepsDecrementingCarriedLifespan() {
        Grid grid = new Grid(1, 10);
        grid.set(0, 9, Cell.SMOKE);
        grid.setFuel(0, 9, 3);
        for (int i = 0; i < 3; i++) grid.step();
        for (int y = 0; y < 10; y++) assertEquals(Cell.EMPTY, grid.get(0, y));
    }
}
