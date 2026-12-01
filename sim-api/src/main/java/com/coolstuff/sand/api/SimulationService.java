package com.coolstuff.sand.api;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SimulationService {

    private record PlaceRequest(int x, int y, Cell type) {}

    private final Grid grid;
    private final ConcurrentLinkedQueue<PlaceRequest> queue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean resetRequested = new AtomicBoolean();
    private final List<SnapshotListener> listeners = new CopyOnWriteArrayList<>();
    private volatile GridSnapshot snapshot;

    @Autowired
    public SimulationService(@Value("${sim.width:128}") int width, @Value("${sim.height:128}") int height) {
        this(new Grid(width, height));
    }

    public SimulationService(Grid grid) {
        this.grid = grid;
        this.snapshot = takeSnapshot();
    }

    public void placeRequest(int x, int y, Cell type) {
        if (!grid.inBounds(x, y)) {
            throw new IllegalArgumentException("Out of bounds: (" + x + "," + y + ")");
        }
        queue.add(new PlaceRequest(x, y, type));
    }

    public void requestReset() {
        resetRequested.set(true);
    }

    public GridSnapshot snapshot() {
        return snapshot;
    }

    public void onSnapshot(SnapshotListener listener) {
        listeners.add(listener);
    }

    @Scheduled(fixedRate = 16)
    public synchronized void tick() {
        if (resetRequested.getAndSet(false)) {
            queue.clear();
            for (int y = 0; y < grid.height(); y++) {
                for (int x = 0; x < grid.width(); x++) {
                    grid.set(x, y, Cell.EMPTY);
                }
            }
        }
        PlaceRequest r;
        while ((r = queue.poll()) != null) {
            grid.set(r.x(), r.y(), r.type());
        }
        grid.step();
        GridSnapshot s = takeSnapshot();
        snapshot = s;
        for (SnapshotListener l : listeners) {
            l.onSnapshot(s);
        }
    }

    private GridSnapshot takeSnapshot() {
        Cell[] cells = new Cell[grid.width() * grid.height()];
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                cells[y * grid.width() + x] = grid.get(x, y);
            }
        }
        return new GridSnapshot(grid.width(), grid.height(), cells);
    }
}
