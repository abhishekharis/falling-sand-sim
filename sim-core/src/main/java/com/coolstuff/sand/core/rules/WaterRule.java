package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Falls like sand, sinking only through less dense cells (so water sinks below oil, and oil, which reuses
 * this rule, falls only into empty space); when blocked down and diagonally, spreads one cell sideways
 * into EMPTY.
 */
public final class WaterRule implements Rule {
    @Override
    public boolean apply(Grid grid, int x, int y) {
        if (SandRule.fall(grid, x, y, grid.get(x, y))) {
            return true;
        }
        int first = ThreadLocalRandom.current().nextBoolean() ? -1 : 1;
        for (int dx : new int[] {first, -first}) {
            int nx = x + dx;
            if (grid.inBounds(nx, y) && grid.get(nx, y) == Cell.EMPTY) {
                grid.swap(x, y, nx, y);
                return true;
            }
        }
        return false;
    }
}
