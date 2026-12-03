package com.coolstuff.sand.api;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * Sends frames to one WebSocket session on a pooled thread, latest frame wins: it holds at most one unsent
 * frame, so a slow session skips stale frames instead of queueing them, and {@link #offer} never blocks.
 */
final class SessionFrameSender {

    private static final long NOT_SENDING = Long.MIN_VALUE;

    private final WebSocketSession session;
    private final Executor sendPool;
    private final Consumer<SessionFrameSender> onSendFailure;
    private final AtomicReference<TextMessage> unsent = new AtomicReference<>();
    private final AtomicBoolean draining = new AtomicBoolean();
    /** {@link System#nanoTime()} when the send in progress started, or {@link #NOT_SENDING}. */
    private volatile long sendStartedNanos = NOT_SENDING;

    SessionFrameSender(WebSocketSession session, Executor sendPool, Consumer<SessionFrameSender> onSendFailure) {
        this.session = session;
        this.sendPool = sendPool;
        this.onSendFailure = onSendFailure;
    }

    WebSocketSession session() {
        return session;
    }

    /** Replaces any frame this session has not started sending, and starts a send if none is running. */
    void offer(TextMessage frame) {
        unsent.set(frame);
        if (draining.compareAndSet(false, true)) {
            sendPool.execute(this::drain);
        }
    }

    /** Whether the send in progress, if any, started more than {@code limitNanos} before {@code nowNanos}. */
    boolean sendInProgressLongerThan(long limitNanos, long nowNanos) {
        long started = sendStartedNanos;
        return started != NOT_SENDING && nowNanos - started > limitNanos;
    }

    void close() {
        try {
            session.close(CloseStatus.SESSION_NOT_RELIABLE);
        } catch (IOException | RuntimeException e) {
            // Already closed or broken: nothing left to release.
        }
    }

    private void drain() {
        while (true) {
            TextMessage frame = unsent.getAndSet(null);
            if (frame == null) {
                draining.set(false);
                // A frame offered after getAndSet but before set(false) saw draining == true and started no
                // drain, so send it from here, unless a newer drain has already claimed it.
                if (unsent.get() == null || !draining.compareAndSet(false, true)) {
                    return;
                }
                continue;
            }
            if (!send(frame)) {
                return; // the session is dropped; draining stays true, so no further drain starts
            }
        }
    }

    private boolean send(TextMessage frame) {
        if (!session.isOpen()) {
            onSendFailure.accept(this);
            return false;
        }
        sendStartedNanos = System.nanoTime();
        try {
            session.sendMessage(frame);
            return true;
        } catch (IOException | RuntimeException e) {
            onSendFailure.accept(this);
            return false;
        } finally {
            sendStartedNanos = NOT_SENDING;
        }
    }
}
