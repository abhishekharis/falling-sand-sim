package com.coolstuff.sand.core.rules;

import com.coolstuff.sand.core.Grid;

/** Per-cell-type behavior. Returns true if it moved/changed the cell at (x, y). */
public interface Rule {
    boolean apply(Grid grid, int x, int y);
}
