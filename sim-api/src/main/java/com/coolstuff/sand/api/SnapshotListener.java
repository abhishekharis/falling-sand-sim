package com.coolstuff.sand.api;

@FunctionalInterface
public interface SnapshotListener {
    void onSnapshot(GridSnapshot snapshot);
}
