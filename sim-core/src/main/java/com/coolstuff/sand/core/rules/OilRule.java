package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;

/** Falls and spreads like water, but rises through water directly above it (oil is less dense). */
public final class OilRule implements Rule {
    private final WaterRule flow = new WaterRule();

    @Override
    public boolean apply(Grid grid, int x, int y) {
        if (flow.apply(grid, x, y)) {
            return true;
        }
        if (y > 0 && grid.get(x, y - 1) == Cell.WATER) {
            grid.swap(x, y, x, y - 1);
            return true;
        }
        return false;
    }
}
