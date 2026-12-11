package com.domino.websocket;

import com.domino.dto.ClientMessage;
import com.domino.dto.ServerEvent;
import com.domino.game.GameErrorCode;
import com.domino.realtime.ClientConnection;
import com.domino.realtime.RoomService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DominoWebSocketHandler extends TextWebSocketHandler {

    private final RoomService roomService;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, SessionConnection> connections = new ConcurrentHashMap<>();

    public DominoWebSocketHandler(RoomService roomService, ObjectMapper objectMapper) {
        this.roomService = roomService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        connections.put(session.getId(), new SessionConnection(session));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        SessionConnection connection = connections.computeIfAbsent(session.getId(), ignored -> new SessionConnection(session));
        ClientMessage parsed;
        try {
            parsed = objectMapper.readValue(message.getPayload(), ClientMessage.class);
        } catch (JsonProcessingException ex) {
            connection.send(ServerEvent.error(GameErrorCode.INVALID_MESSAGE.name(), "Invalid JSON payload"));
            return;
        }
        roomService.handle(connection, parsed);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        cleanup(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        cleanup(session);
    }

    private void cleanup(WebSocketSession session) {
        SessionConnection connection = connections.remove(session.getId());
        if (connection != null) {
            roomService.onDisconnect(connection);
        }
    }

    private final class SessionConnection implements ClientConnection {

        private final WebSocketSession session;
        private final Object sendLock = new Object();

        private SessionConnection(WebSocketSession session) {
            this.session = session;
        }

        @Override
        public String id() {
            return session.getId();
        }

        @Override
        public void send(ServerEvent event) {
            if (!session.isOpen()) {
                return;
            }
            String json;
            try {
                json = objectMapper.writeValueAsString(event);
            } catch (JsonProcessingException ex) {
                return;
            }
            synchronized (sendLock) {
                if (!session.isOpen()) {
                    return;
                }
                try {
                    session.sendMessage(new TextMessage(json));
                } catch (IOException ignored) {
                    // Closed asynchronously; disconnect callback will clean up state.
                }
            }
        }

        @Override
        public void close(int code, String reason) {
            synchronized (sendLock) {
                if (!session.isOpen()) {
                    return;
                }
                try {
                    session.close(new CloseStatus(code, reason));
                } catch (IOException ignored) {
                }
            }
        }

        @Override
        public boolean isOpen() {
            return session.isOpen();
        }
    }
}
