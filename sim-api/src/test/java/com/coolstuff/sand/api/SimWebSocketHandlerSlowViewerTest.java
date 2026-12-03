package com.coolstuff.sand.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.coolstuff.sand.core.Cell;
import com.coolstuff.sand.core.Grid;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.adapter.standard.StandardWebSocketSession;

/** A viewer whose send blocks must never stall the simulation or the other viewers. */
class SimWebSocketHandlerSlowViewerTest {
    private static final Duration WAIT = Duration.ofSeconds(5);

    // Tall and narrow: a dropped grain falls one row per tick, so every frame for ~100 ticks is different.
    private final SimulationService service = new SimulationService(new Grid(4, 128));
    private final List<FakeWebSocketSession> sessions = new ArrayList<>();
    private SimWebSocketHandler handler;
    private volatile Thread tickThread;

    @AfterEach
    void tearDown() {
        sessions.forEach(FakeWebSocketSession::unblock);
        if (handler != null) {
            handler.destroy();
        }
    }

    @Test
    void ticksStayPromptWhileAViewerSendIsBlocked() {
        handler = new SimWebSocketHandler(service);
        FakeWebSocketSession stuck = connect(FakeWebSocketSession.blocking("stuck"));
        assertTimeoutPreemptively(WAIT, () -> {
            service.tick();
            assertTrue(stuck.awaitFirstSendStarted(WAIT), "a send to the stuck viewer started");
            long start = System.nanoTime();
            for (int i = 0; i < 200; i++) service.tick();
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            assertTrue(elapsedMs < 2000, "200 ticks took " + elapsedMs + " ms while a viewer's send was blocked");
        });
    }

    @Test
    void healthyViewersStillReceiveTheLatestFrameSerialisedOnceOffTheTickThread() throws Exception {
        handler = new SimWebSocketHandler(service);
        FakeWebSocketSession stuck = connect(FakeWebSocketSession.blocking("stuck"));
        FakeWebSocketSession healthyA = connect(FakeWebSocketSession.healthy("healthy-a"));
        FakeWebSocketSession healthyB = connect(FakeWebSocketSession.healthy("healthy-b"));
        service.onSnapshot(s -> tickThread = Thread.currentThread());
        service.placeRequest(1, 0, Cell.SAND);
        assertTimeoutPreemptively(WAIT, () -> {
            service.tick();
            assertTrue(stuck.awaitFirstSendStarted(WAIT), "a send to the stuck viewer started");
            for (int i = 0; i < 50; i++) service.tick();
        });
        String latest = json(service.snapshot());
        TextMessage a = healthyA.awaitDelivered(latest, WAIT);
        TextMessage b = healthyB.awaitDelivered(latest, WAIT);
        assertSame(a, b, "a frame is serialised once and the same message goes to every viewer");
        assertNotSame(tickThread, healthyA.lastSenderThread(), "frames are sent off the tick thread");
        assertNotSame(tickThread, healthyB.lastSenderThread(), "frames are sent off the tick thread");
    }

    @Test
    void slowViewerSkipsStaleFramesAndThenGetsTheLatest() throws Exception {
        handler = new SimWebSocketHandler(service);
        FakeWebSocketSession slow = connect(FakeWebSocketSession.blocking("slow"));
        FakeWebSocketSession probe = connect(FakeWebSocketSession.healthy("probe"));
        service.placeRequest(1, 0, Cell.SAND);
        assertTimeoutPreemptively(WAIT, () -> {
            service.tick();
            assertTrue(slow.awaitFirstSendStarted(WAIT), "a send to the slow viewer started");
            for (int i = 0; i < 50; i++) service.tick(); // 50 more frames while the viewer is stuck
        });
        String latest = json(service.snapshot());
        probe.awaitDelivered(latest, WAIT); // by now every frame has been serialised and offered
        slow.unblock();
        slow.awaitDelivered(latest, WAIT);
        // The stuck first frame, then the newest one (at most one in-between if the unblock raced the last offer).
        assertTrue(slow.sendCount() <= 3,
                "the slow viewer was sent " + slow.sendCount() + " of 51 frames; stale frames must be skipped, not queued");
    }

    @Test
    void viewerWhoseSendExceedsTheTimeLimitIsClosedAndGetsNoMoreFrames() throws Exception {
        handler = new SimWebSocketHandler(service, Duration.ofMillis(500));
        FakeWebSocketSession stuck = connect(FakeWebSocketSession.blocking("stuck"));
        FakeWebSocketSession healthy = connect(FakeWebSocketSession.healthy("healthy"));
        assertTimeoutPreemptively(WAIT, () -> {
            service.tick();
            assertTrue(stuck.awaitClosed(WAIT), "the stuck viewer was closed");
        });
        assertEquals(CloseStatus.SESSION_NOT_RELIABLE, stuck.closeStatus());
        int sendsWhenClosed = stuck.sendCount();
        service.placeRequest(1, 0, Cell.SAND);
        for (int i = 0; i < 10; i++) service.tick();
        healthy.awaitDelivered(json(service.snapshot()), WAIT);
        assertTrue(healthy.isOpen(), "the healthy viewer stays connected");
        assertEquals(sendsWhenClosed, stuck.sendCount(), "a closed viewer is sent no more frames");
    }

    @Test
    void capsTomcatsOwnBlockingSendAtTheSendTimeLimit() {
        handler = new SimWebSocketHandler(service, Duration.ofMillis(1500));
        Map<String, Object> userProperties = new HashMap<>();
        jakarta.websocket.Session container = mock(jakarta.websocket.Session.class);
        when(container.getUserProperties()).thenReturn(userProperties);
        StandardWebSocketSession session = new StandardWebSocketSession(null, null, null, null);
        session.initializeNativeSession(container);
        handler.afterConnectionEstablished(session);
        // Tomcat reads this per send; without it a stuck write blocks for its 20 s default.
        assertEquals(1500L, userProperties.get("org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT"));
    }

    private FakeWebSocketSession connect(FakeWebSocketSession session) {
        sessions.add(session);
        handler.afterConnectionEstablished(session);
        return session;
    }

    private static String json(GridSnapshot snapshot) throws Exception {
        return new ObjectMapper().writeValueAsString(snapshot);
    }
}
