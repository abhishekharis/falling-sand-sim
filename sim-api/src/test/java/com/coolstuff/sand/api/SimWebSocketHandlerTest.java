package com.coolstuff.sand.api;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.WebSocketClient;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SimWebSocketHandlerTest {
    @LocalServerPort int port;
    @Autowired SimulationService simulationService;

    @Test
    void connectingClientReceivesAFrameAfterOneTick() throws Exception {
        // a 128x128 JSON frame exceeds the default 8KB client text buffer
        jakarta.websocket.WebSocketContainer container = jakarta.websocket.ContainerProvider.getWebSocketContainer();
        container.setDefaultMaxTextMessageBufferSize(1024 * 1024);
        WebSocketClient client = new StandardWebSocketClient(container);
        CompletableFuture<String> received = new CompletableFuture<>();
        client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                received.complete(message.getPayload());
            }
        }, "ws://localhost:" + port + "/ws/grid").get(5, TimeUnit.SECONDS);
        simulationService.tick();
        String frame = received.get(2, TimeUnit.SECONDS);
        assertTrue(frame.contains("\"width\""));
    }
}
