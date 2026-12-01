package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.concurrent.ThreadLocalRandom;

/** Ignites adjacent oil with probability 0.3 per neighbor per tick; burns out into smoke. */
public final class FireRule implements Rule {
    static final double IGNITE_CHANCE = 0.3;
    private static final int[][] NEIGHBORS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    @Override
    public boolean apply(Grid grid, int x, int y) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int[] d : NEIGHBORS) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (grid.inBounds(nx, ny) && grid.get(nx, ny) == Cell.OIL && rnd.nextDouble() < IGNITE_CHANCE) {
                grid.set(nx, ny, Cell.FIRE);
            }
        }
        if (grid.decrementFuel(x, y) <= 0) {
            grid.set(x, y, Cell.SMOKE);
        }
        return true;
    }
}
