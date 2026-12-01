package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.concurrent.ThreadLocalRandom;

public final class SandRule implements Rule {
    @Override
    public boolean apply(Grid grid, int x, int y) {
        int ny = y + 1;
        if (ny >= grid.height()) {
            return false;
        }
        if (grid.get(x, ny) == Cell.EMPTY) {
            return move(grid, x, y, x, ny);
        }
        int first = ThreadLocalRandom.current().nextBoolean() ? -1 : 1;
        for (int dx : new int[] {first, -first}) {
            int nx = x + dx;
            if (grid.inBounds(nx, ny) && grid.get(nx, ny) == Cell.EMPTY) {
                return move(grid, x, y, nx, ny);
            }
        }
        return false;
    }

    private static boolean move(Grid grid, int x, int y, int nx, int ny) {
        grid.set(nx, ny, grid.get(x, y));
        grid.set(x, y, Cell.EMPTY);
        return true;
    }
}
