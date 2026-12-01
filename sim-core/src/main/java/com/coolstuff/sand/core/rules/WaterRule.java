package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.concurrent.ThreadLocalRandom;

/** Falls like sand; when blocked down and diagonally, spreads one cell sideways. */
public final class WaterRule implements Rule {
    private final SandRule fall = new SandRule();

    @Override
    public boolean apply(Grid grid, int x, int y) {
        if (fall.apply(grid, x, y)) {
            return true;
        }
        int first = ThreadLocalRandom.current().nextBoolean() ? -1 : 1;
        for (int dx : new int[] {first, -first}) {
            int nx = x + dx;
            if (grid.inBounds(nx, y) && grid.get(nx, y) == Cell.EMPTY) {
                grid.set(nx, y, grid.get(x, y));
                grid.set(x, y, Cell.EMPTY);
                return true;
            }
        }
        return false;
    }
}
