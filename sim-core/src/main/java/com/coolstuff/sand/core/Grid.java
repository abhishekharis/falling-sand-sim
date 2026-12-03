package com.coolstuff.sand.core;

import com.coolstuff.sand.core.rules.Rule;
import com.coolstuff.sand.core.rules.FireRule;
import com.coolstuff.sand.core.rules.OilRule;
import com.coolstuff.sand.core.rules.SandRule;
import com.coolstuff.sand.core.rules.SmokeRule;
import com.coolstuff.sand.core.rules.WaterRule;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Fixed-size 2D grid of cells, stored as a flat row-major array indexed {@code y * width + x}. */
public final class Grid {

    private final int width;
    private final int height;
    private final Cell[] cells;
    /** Per-cell fuel (FIRE) / lifespan (SMOKE) in ticks; travels with the cell on swap(). */
    private final int[] fuel;
    /** Cells written this step(); null outside step(). Destination-based "already moved" tracking. */
    private boolean[] written;
    /** Cells (and neighbors of cells) mutated since the last step(); consumed by the next step(). */
    private boolean[] pending;
    private boolean[] active;

    /** Default fuel seeded when FIRE is placed via set(). */
    public static final int FIRE_FUEL = 30;
    /** Default lifespan seeded when SMOKE is placed via set(). */
    public static final int SMOKE_LIFESPAN = 40;

    /** Cell type -> Rule dispatch. Later tasks add one entry each. */
    private static final Map<Cell, Rule> RULES = new EnumMap<>(Cell.class);

    static {
        RULES.put(Cell.SAND, new SandRule());
        RULES.put(Cell.WATER, new WaterRule());
        RULES.put(Cell.OIL, new OilRule());
        RULES.put(Cell.FIRE, new FireRule());
        RULES.put(Cell.SMOKE, new SmokeRule());
    }

    public Grid(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Grid dimensions must be at least 1x1, got " + width + "x" + height);
        }
        int size;
        try {
            size = Math.multiplyExact(width, height);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Grid " + width + "x" + height + " has too many cells", e);
        }
        this.width = width;
        this.height = height;
        this.cells = new Cell[size];
        this.fuel = new int[size];
        this.pending = new boolean[size];
        this.active = new boolean[size];
        Arrays.fill(cells, Cell.EMPTY);
    }

    public Cell get(int x, int y) {
        return cells[index(x, y)];
    }

    public void set(int x, int y, Cell c) {
        int i = index(x, y);
        cells[i] = c;
        activate(x, y);
        fuel[i] = c == Cell.FIRE ? FIRE_FUEL : c == Cell.SMOKE ? SMOKE_LIFESPAN : 0;
        if (written != null) {
            written[i] = true;
        }
    }

    /** Swap two cells together with their fuel values; marks both written this step. */
    public void swap(int x1, int y1, int x2, int y2) {
        int a = index(x1, y1);
        int b = index(x2, y2);
        Cell c = cells[a];
        cells[a] = cells[b];
        cells[b] = c;
        activate(x1, y1);
        activate(x2, y2);
        int f = fuel[a];
        fuel[a] = fuel[b];
        fuel[b] = f;
        if (written != null) {
            written[a] = true;
            written[b] = true;
        }
    }

    public void setFuel(int x, int y, int ticks) {
        fuel[index(x, y)] = ticks;
    }

    /** Decrements (not below zero) and returns the new fuel value. */
    public int decrementFuel(int x, int y) {
        int i = index(x, y);
        if (fuel[i] > 0) {
            fuel[i]--;
        }
        return fuel[i];
    }

    /**
     * Marks a cell and its 8 neighbors to be considered on the next step(). During step() they are also
     * activated for the rest of the current step, so a cell whose support just moved away is still processed
     * this tick (as a full scan would), instead of one tick late.
     */
    private void activate(int x, int y) {
        for (int ny = Math.max(0, y - 1); ny <= Math.min(height - 1, y + 1); ny++) {
            for (int nx = Math.max(0, x - 1); nx <= Math.min(width - 1, x + 1); nx++) {
                int i = ny * width + nx;
                pending[i] = true;
                if (written != null) {
                    active[i] = true;
                }
            }
        }
    }

    /**
     * Advance one tick: scan bottom-to-top, skipping cells written earlier in this same tick and
     * cells not active (nothing changed in their neighborhood). FIRE/SMOKE stay active (timers).
     */
    public void step() {
        boolean[] tmp = active;
        active = pending;
        pending = tmp;
        Arrays.fill(pending, false);
        written = new boolean[cells.length];
        try {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            for (int y = height - 1; y >= 0; y--) {
                boolean ltr = rnd.nextBoolean();
                for (int i = 0; i < width; i++) {
                    int x = ltr ? i : width - 1 - i;
                    int idx = y * width + x;
                    if (!active[idx] || written[idx]) {
                        continue;
                    }
                    Cell c = cells[idx];
                    Rule rule = RULES.get(c);
                    if (rule != null) {
                        rule.apply(this, x, y);
                        if (c == Cell.FIRE || c == Cell.SMOKE) {
                            pending[idx] = true;
                        }
                    }
                }
            }
        } finally {
            written = null;
        }
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    private int index(int x, int y) {
        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException("(" + x + ", " + y + ") outside " + width + "x" + height + " grid");
        }
        return y * width + x;
    }
}
