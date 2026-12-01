package com.coolstuff.sand.api;

import static org.junit.jupiter.api.Assertions.*;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
    void concurrentPlaceRequestsDuringTickDoNotThrow() throws InterruptedException {
        SimulationService service = new SimulationService(new Grid(50, 50));
        ExecutorService pool = Executors.newFixedThreadPool(4);
        for (int i = 0; i < 1000; i++) {
            int x = i % 50, y = (i / 50) % 50;
            pool.submit(() -> service.placeRequest(x, y, Cell.SAND));
        }
        pool.submit(service::tick);
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
    }
}
