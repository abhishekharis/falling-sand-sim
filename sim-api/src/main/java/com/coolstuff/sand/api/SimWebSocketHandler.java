package com.coolstuff.sand.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class SimWebSocketHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();
    private final ObjectMapper mapper = new ObjectMapper();

    public SimWebSocketHandler(SimulationService service) {
        service.onSnapshot(this::broadcast);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }

    private void broadcast(GridSnapshot snapshot) {
        if (sessions.isEmpty()) return;
        TextMessage msg;
        try {
            msg = new TextMessage(mapper.writeValueAsString(snapshot));
        } catch (IOException e) {
            return;
        }
        for (WebSocketSession s : sessions) {
            try {
                synchronized (s) {
                    if (s.isOpen()) s.sendMessage(msg);
                }
            } catch (IOException | RuntimeException e) {
                sessions.remove(s);
            }
        }
    }
}
