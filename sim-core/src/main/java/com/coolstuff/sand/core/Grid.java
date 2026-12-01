package com.coolstuff.sand.core;

import java.util.Arrays;

/** Fixed-size 2D grid of cells, stored as a flat row-major array indexed {@code y * width + x}. */
public final class Grid {

    private final int width;
    private final int height;
    private final Cell[] cells;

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
        cells[index(x, y)] = c;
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
