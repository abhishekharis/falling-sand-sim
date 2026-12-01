package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;

/** Rises one row per tick into empty space; dissipates when its lifespan runs out. */
public final class SmokeRule implements Rule {
    @Override
    public boolean apply(Grid grid, int x, int y) {
        if (grid.decrementFuel(x, y) <= 0) {
            grid.set(x, y, Cell.EMPTY);
            return true;
        }
        if (y > 0 && grid.get(x, y - 1) == Cell.EMPTY) {
            grid.swap(x, y, x, y - 1);
            return true;
        }
        return false;
    }
}
