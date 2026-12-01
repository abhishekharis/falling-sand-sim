package com.coolstuff.sand.core;

import com.coolstuff.sand.core.rules.Rule;
import com.coolstuff.sand.core.rules.OilRule;
import com.coolstuff.sand.core.rules.SandRule;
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
    /** Cells written this step(); null outside step(). Destination-based "already moved" tracking. */
    private boolean[] written;

    /** Cell type -> Rule dispatch. Later tasks add one entry each. */
    private static final Map<Cell, Rule> RULES = new EnumMap<>(Cell.class);

    static {
        RULES.put(Cell.SAND, new SandRule());
        RULES.put(Cell.WATER, new WaterRule());
        RULES.put(Cell.OIL, new OilRule());
    }

    public Grid(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new Cell[width * height];
        Arrays.fill(cells, Cell.EMPTY);
    }

    public Cell get(int x, int y) {
        return cells[index(x, y)];
    }

    public void set(int x, int y, Cell c) {
        int i = index(x, y);
        cells[i] = c;
        if (written != null) {
            written[i] = true;
        }
    }

    /** Advance one tick: scan bottom-to-top, skipping cells written earlier in this same tick. */
    public void step() {
        written = new boolean[cells.length];
        try {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            for (int y = height - 1; y >= 0; y--) {
                boolean ltr = rnd.nextBoolean();
                for (int i = 0; i < width; i++) {
                    int x = ltr ? i : width - 1 - i;
                    if (written[y * width + x]) {
                        continue;
                    }
                    Rule rule = RULES.get(cells[y * width + x]);
                    if (rule != null) {
                        rule.apply(this, x, y);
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
