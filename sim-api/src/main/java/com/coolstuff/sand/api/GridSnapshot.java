package com.coolstuff.sand.api;

import com.coolstuff.sand.core.Cell;

public record GridSnapshot(int width, int height, Cell[] cells) {}
