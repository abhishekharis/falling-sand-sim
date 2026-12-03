package com.coolstuff.sand.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.NativeWebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * Streams every tick's grid to the /ws/grid viewers without the tick thread ever serialising, doing I/O or
 * waiting on a viewer. The tick thread only hands over the newest snapshot. One frame thread serialises it
 * once and offers the same message to each session's {@link SessionFrameSender}, which sends on a pooled
 * thread and keeps only the newest unsent frame. A viewer whose send runs past the send time limit is closed;
 * the browser reconnects.
 */
@Component
public class SimWebSocketHandler extends TextWebSocketHandler implements DisposableBean {

    /** A send still in progress after this long marks its viewer as stalled. */
    static final Duration DEFAULT_SEND_TIME_LIMIT = Duration.ofSeconds(5);

    /** Tomcat's per-session cap on one blocking send (20 s by default); set to the send time limit. */
    private static final String TOMCAT_BLOCKING_SEND_TIMEOUT = "org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT";

    private final Map<WebSocketSession, SessionFrameSender> senders = new ConcurrentHashMap<>();
    private final ObjectMapper mapper = new ObjectMapper();
    /** The newest snapshot not yet serialised; null once the frame thread has taken it. */
    private final AtomicReference<GridSnapshot> unsentSnapshot = new AtomicReference<>();
    private final Duration sendTimeLimit;
    private final ScheduledExecutorService frameThread =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("ws-frames").daemon().factory());
    private final ExecutorService sendPool =
            Executors.newCachedThreadPool(Thread.ofPlatform().name("ws-send-", 1).daemon().factory());

    @Autowired
    public SimWebSocketHandler(SimulationService service) {
        this(service, DEFAULT_SEND_TIME_LIMIT);
    }

    SimWebSocketHandler(SimulationService service, Duration sendTimeLimit) {
        this.sendTimeLimit = sendTimeLimit;
        long checkMillis = Math.max(10, sendTimeLimit.toMillis() / 4);
        frameThread.scheduleWithFixedDelay(this::closeStalledSessions, checkMillis, checkMillis, TimeUnit.MILLISECONDS);
        service.onSnapshot(this::onSnapshot);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        capContainerBlockingSend(session);
        senders.put(session, new SessionFrameSender(session, sendPool, this::dropAfterSendFailure));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        senders.remove(session);
    }

    @Override
    public void destroy() {
        frameThread.shutdownNow();
        sendPool.shutdownNow();
    }

    /** Tick thread: record the newest snapshot and wake the frame thread. Never serialises, sends or waits. */
    private void onSnapshot(GridSnapshot snapshot) {
        if (senders.isEmpty()) {
            return;
        }
        if (unsentSnapshot.getAndSet(snapshot) == null) {
            try {
                frameThread.execute(this::serialiseAndOffer);
            } catch (RejectedExecutionException e) {
                // Shutting down: no more frames.
            }
        }
    }

    /** Frame thread: serialise the newest snapshot once and offer that one message to every viewer. */
    private void serialiseAndOffer() {
        GridSnapshot snapshot = unsentSnapshot.getAndSet(null);
        if (snapshot == null) {
            return;
        }
        TextMessage frame;
        try {
            frame = new TextMessage(mapper.writeValueAsString(snapshot));
        } catch (JsonProcessingException e) {
            return;
        }
        try {
            for (SessionFrameSender sender : senders.values()) {
                sender.offer(frame);
            }
        } catch (RejectedExecutionException e) {
            // Shutting down: no more frames.
        }
    }

    /** Frame thread, periodically: drop and close every viewer whose send has run past the limit. */
    private void closeStalledSessions() {
        long now = System.nanoTime();
        long limitNanos = sendTimeLimit.toNanos();
        for (SessionFrameSender sender : senders.values()) {
            if (sender.sendInProgressLongerThan(limitNanos, now) && senders.remove(sender.session(), sender)) {
                try {
                    // Closing can wait behind the stuck send, so it must not run on the frame thread.
                    sendPool.execute(sender::close);
                } catch (RejectedExecutionException e) {
                    return; // shutting down
                }
            }
        }
    }

    /** Send thread: the session failed or was closed mid-send; stop sending to it. */
    private void dropAfterSendFailure(SessionFrameSender sender) {
        senders.remove(sender.session(), sender);
        sender.close();
    }

    /** So that on Tomcat the stuck write itself also gives up at the send time limit, not after 20 s. */
    private void capContainerBlockingSend(WebSocketSession session) {
        if (session instanceof NativeWebSocketSession nativeSession
                && nativeSession.getNativeSession() instanceof jakarta.websocket.Session container) {
            container.getUserProperties().put(TOMCAT_BLOCKING_SEND_TIMEOUT, sendTimeLimit.toMillis());
        }
    }
}
