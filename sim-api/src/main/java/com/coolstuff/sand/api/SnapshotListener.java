package com.coolstuff.sand.api;

/**
 * Called once per tick with the newly published snapshot, on the simulation thread and inside the
 * synchronized {@code tick()}. Implementations must return quickly: never block, wait or do I/O here (hand
 * the snapshot to another thread instead), or the whole simulation stalls.
 */
@FunctionalInterface
public interface SnapshotListener {
    void onSnapshot(GridSnapshot snapshot);
}
