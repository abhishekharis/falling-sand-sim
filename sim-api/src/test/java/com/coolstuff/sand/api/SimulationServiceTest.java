package com.coolstuff.sand.api;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class SimulationServiceTest {
    @Test
    void placeRequestIsAppliedOnNextTickNotImmediately() {
        Grid grid = new Grid(5, 5);
        grid.set(1, 3, Cell.STONE); // diagonal slide targets must be blocked too
        grid.set(2, 3, Cell.STONE);
        grid.set(3, 3, Cell.STONE);
        SimulationService service = new SimulationService(grid);
        service.placeRequest(2, 2, Cell.SAND);
        assertEquals(Cell.EMPTY, service.snapshot().cells()[2 * 5 + 2]);
        service.tick();
        assertEquals(Cell.SAND, service.snapshot().cells()[2 * 5 + 2]);
    }

    @Test
    void concurrentPlaceRequestsDuringTickDoNotThrow() throws Exception {
        SimulationService service = new SimulationService(new Grid(50, 50));
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < 1000; i++) {
                int x = i % 50, y = (i / 50) % 50;
                futures.add(pool.submit(() -> service.placeRequest(x, y, Cell.SAND)));
                if (i % 50 == 0) {
                    futures.add(pool.submit(service::tick)); // 20 ticks interleaved with the placements
                }
            }
            for (Future<?> f : futures) {
                f.get(5, TimeUnit.SECONDS); // rethrows anything a placement or a tick threw
            }
        } finally {
            pool.shutdownNow();
        }
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        service.tick(); // applies any placements queued after the last interleaved tick
        assertTrue(Arrays.asList(service.snapshot().cells()).contains(Cell.SAND), "placements reached the grid");
    }
}
