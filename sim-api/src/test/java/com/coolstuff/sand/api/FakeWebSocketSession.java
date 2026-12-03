package com.coolstuff.sand.api;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.security.Principal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpHeaders;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketExtension;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * In-memory {@link WebSocketSession} that records what it was sent. A "blocking" session parks every send
 * until {@link #unblock()} or until it is closed; closing aborts the parked send with an IOException, the
 * way a container aborts a stuck write.
 */
final class FakeWebSocketSession implements WebSocketSession {
    private final String id;
    private final CountDownLatch release;
    private final CountDownLatch firstSendStarted = new CountDownLatch(1);
    private final CountDownLatch closed = new CountDownLatch(1);
    private final List<TextMessage> delivered = new CopyOnWriteArrayList<>();
    private final AtomicInteger sendCount = new AtomicInteger();
    private final Map<String, Object> attributes = new ConcurrentHashMap<>();
    private volatile boolean open = true;
    private volatile CloseStatus closeStatus;
    private volatile Thread lastSenderThread;

    private FakeWebSocketSession(String id, CountDownLatch release) {
        this.id = id;
        this.release = release;
    }

    static FakeWebSocketSession healthy(String id) {
        return new FakeWebSocketSession(id, new CountDownLatch(0));
    }

    static FakeWebSocketSession blocking(String id) {
        return new FakeWebSocketSession(id, new CountDownLatch(1));
    }

    @Override
    public void sendMessage(WebSocketMessage<?> message) throws IOException {
        sendCount.incrementAndGet();
        lastSenderThread = Thread.currentThread();
        firstSendStarted.countDown();
        try {
            release.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while sending", e);
        }
        if (!open) {
            throw new IOException(id + " was closed while sending");
        }
        delivered.add((TextMessage) message);
    }

    void unblock() {
        release.countDown();
    }

    boolean awaitFirstSendStarted(Duration timeout) throws InterruptedException {
        return firstSendStarted.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    boolean awaitClosed(Duration timeout) throws InterruptedException {
        return closed.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Waits until a frame with exactly this payload has been delivered, and returns that message. */
    TextMessage awaitDelivered(String payload, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        do {
            for (TextMessage m : delivered) {
                if (m.getPayload().equals(payload)) {
                    return m;
                }
            }
            Thread.sleep(5);
        } while (System.nanoTime() < deadline);
        throw new AssertionError(id + " was not delivered the expected frame within " + timeout);
    }

    int sendCount() {
        return sendCount.get();
    }

    Thread lastSenderThread() {
        return lastSenderThread;
    }

    CloseStatus closeStatus() {
        return closeStatus;
    }

    @Override
    public void close() {
        close(CloseStatus.NORMAL);
    }

    @Override
    public void close(CloseStatus status) {
        open = false;
        closeStatus = status;
        closed.countDown();
        release.countDown();
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public URI getUri() {
        return null;
    }

    @Override
    public HttpHeaders getHandshakeHeaders() {
        return new HttpHeaders();
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Principal getPrincipal() {
        return null;
    }

    @Override
    public InetSocketAddress getLocalAddress() {
        return null;
    }

    @Override
    public InetSocketAddress getRemoteAddress() {
        return null;
    }

    @Override
    public String getAcceptedProtocol() {
        return null;
    }

    @Override
    public void setTextMessageSizeLimit(int messageSizeLimit) {}

    @Override
    public int getTextMessageSizeLimit() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void setBinaryMessageSizeLimit(int messageSizeLimit) {}

    @Override
    public int getBinaryMessageSizeLimit() {
        return Integer.MAX_VALUE;
    }

    @Override
    public List<WebSocketExtension> getExtensions() {
        return List.of();
    }
}
