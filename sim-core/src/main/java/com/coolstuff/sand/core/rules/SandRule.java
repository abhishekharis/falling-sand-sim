package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.concurrent.ThreadLocalRandom;

/** Falls straight down, else diagonally down, sinking through any less dense liquid. */
public final class SandRule implements Rule {
    @Override
    public boolean apply(Grid grid, int x, int y) {
        return fall(grid, x, y, Cell.SAND);
    }

    /**
     * Moves the {@code mover} at (x, y) one row down, straight if possible, else diagonally (random side
     * first), into a strictly less dense cell, swapping the two so fuel travels and both are marked written.
     * Density order: SAND > WATER > OIL > EMPTY. STONE, FIRE and SMOKE are never displaced.
     */
    static boolean fall(Grid grid, int x, int y, Cell mover) {
        int ny = y + 1;
        if (ny >= grid.height()) {
            return false;
        }
        if (sinksInto(mover, grid.get(x, ny))) {
            grid.swap(x, y, x, ny);
            return true;
        }
        int first = ThreadLocalRandom.current().nextBoolean() ? -1 : 1;
        for (int dx : new int[] {first, -first}) {
            int nx = x + dx;
            if (grid.inBounds(nx, ny) && sinksInto(mover, grid.get(nx, ny))) {
                grid.swap(x, y, nx, ny);
                return true;
            }
        }
        return false;
    }

    private static boolean sinksInto(Cell mover, Cell target) {
        int targetDensity = density(target);
        return targetDensity >= 0 && targetDensity < density(mover);
    }

    /** Falling density, or -1 for cells that are never displaced by falling (STONE, FIRE, SMOKE). */
    private static int density(Cell c) {
        return switch (c) {
            case EMPTY -> 0;
            case OIL -> 1;
            case WATER -> 2;
            case SAND -> 3;
            default -> -1;
        };
    }
}
