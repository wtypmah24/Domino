package com.domino.websocket;

import com.domino.dto.ClientMessage;
import com.domino.dto.MoveView;
import com.domino.dto.ServerEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointAndFrontendIndexAreServed() {
        ResponseEntity<String> health = restTemplate.getForEntity("/api/health", String.class);
        assertEquals(HttpStatus.OK, health.getStatusCode());
        assertTrue(health.getBody() != null && health.getBody().contains("ok"));

        ResponseEntity<String> index = restTemplate.getForEntity("/", String.class);
        assertEquals(HttpStatus.OK, index.getStatusCode());
        assertTrue(index.getBody() != null && index.getBody().contains("KOZEL"));
    }

    private static final class TestClient extends TextWebSocketHandler implements AutoCloseable {
        private final ObjectMapper mapper;
        private final BlockingQueue<ServerEvent> inbox = new LinkedBlockingQueue<>();
        private WebSocketSession session;

        TestClient(ObjectMapper mapper) {
            this.mapper = mapper;
        }

        void connect(int port) throws Exception {
            StandardWebSocketClient client = new StandardWebSocketClient();
            this.session = client.execute(
                    this,
                    new WebSocketHttpHeaders(),
                    URI.create("ws://localhost:" + port + "/ws")
            ).get(5, TimeUnit.SECONDS);
        }

        @Override
        protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
            inbox.put(mapper.readValue(message.getPayload(), ServerEvent.class));
        }

        void send(ClientMessage msg) throws Exception {
            session.sendMessage(new TextMessage(mapper.writeValueAsString(msg)));
        }

        ServerEvent await(String expectedType) throws Exception {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (true) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    throw new AssertionError("Timed out waiting for event " + expectedType);
                }
                ServerEvent event = inbox.poll(remaining, TimeUnit.NANOSECONDS);
                if (event == null) {
                    throw new AssertionError("Timed out waiting for event " + expectedType);
                }
                if (expectedType.equals(event.type())) {
                    return event;
                }
            }
        }

        ServerEvent next() throws Exception {
            ServerEvent event = inbox.poll(5, TimeUnit.SECONDS);
            assertNotNull(event, "Expected WebSocket event");
            return event;
        }

        @Override
        public void close() throws Exception {
            if (session != null && session.isOpen()) {
                session.close(CloseStatus.NORMAL);
            }
        }
    }

    private static ClientMessage msg(String type, String nickname, String roomCode, Integer maxPlayers, String token, Integer tileId, String end) {
        return new ClientMessage(type, nickname, roomCode, maxPlayers, token, tileId, end);
    }

    @Test
    void twoPlayersPlayRoundReconnectAndLeaveOverWebSocket() throws Exception {
        try (TestClient alice = new TestClient(objectMapper);
             TestClient bob = new TestClient(objectMapper)) {

            alice.connect(port);
            bob.connect(port);

            alice.send(msg("CREATE_ROOM", "Alice", null, 2, null, null, null));
            ServerEvent created = alice.await("ROOM_CREATED");
            String roomCode = created.state().roomCode();
            String aliceToken = created.rejoinToken();
            assertNotNull(roomCode);
            assertNotNull(aliceToken);

            bob.send(msg("JOIN_ROOM", "Bob", roomCode, null, null, null, null));
            ServerEvent bobJoined = bob.await("PLAYER_JOINED");
            String bobToken = bobJoined.rejoinToken();
            assertNotNull(bobToken);

            ServerEvent aliceSawJoin = alice.await("PLAYER_JOINED");
            assertNull(aliceSawJoin.rejoinToken());
            assertEquals(2, aliceSawJoin.state().players().size());

            alice.send(msg("START_GAME", null, null, null, null, null, null));
            ServerEvent aliceStart = alice.await("GAME_STARTED");
            ServerEvent bobStart = bob.await("GAME_STARTED");
            assertEquals(7, aliceStart.state().yourHand().size());
            assertEquals(7, bobStart.state().yourHand().size());

            // Test reconnect mid-game for Bob
            bob.close();
            ServerEvent disconnected = alice.await("PLAYER_DISCONNECTED");
            assertNull(disconnected.state().revealedHands());

            try (TestClient bobRejoined = new TestClient(objectMapper)) {
                bobRejoined.connect(port);
                bobRejoined.send(msg("RECONNECT", null, roomCode, null, bobToken, null, null));
                ServerEvent bobRestored = bobRejoined.await("PLAYER_RECONNECTED");
                assertEquals(bobStart.state().yourHand(), bobRestored.state().yourHand());
                assertEquals("PLAYING", bobRestored.state().phase());
                ServerEvent aliceReconnected = alice.await("PLAYER_RECONNECTED");

                // Play the opening tile, then change direction over WebSocket and verify both players & reconnect see it
                var aliceState = aliceReconnected.state();
                var bobState = bobRestored.state();
                if (aliceState.chain().isEmpty()) {
                    TestClient opener = aliceState.yourTurn() ? alice : bobRejoined;
                    var openerState = aliceState.yourTurn() ? aliceState : bobState;
                    MoveView openMove = openerState.actions().moves().get(0);
                    opener.send(msg("PLAY_TILE", null, null, null, null, openMove.tileId(), openMove.end()));
                    aliceState = alice.next().state();
                    bobState = bobRejoined.next().state();
                    assertEquals("ANCHOR", aliceState.chain().get(0).direction());

                    alice.send(new ClientMessage("SET_CHAIN_DIRECTION", null, null, null, null, null, "RIGHT", "DOWN", null));
                    ServerEvent aDir = alice.await("GAME_STATE_UPDATED");
                    ServerEvent bDir = bobRejoined.await("GAME_STATE_UPDATED");
                    assertEquals("DOWN", aDir.state().rightDirection());
                    assertEquals("DOWN", bDir.state().rightDirection());
                    aliceState = aDir.state();
                    bobState = bDir.state();
                }

                // Play the round to completion over WebSocket
                int guard = 0;
                while (!"FINISHED".equals(aliceState.phase()) && guard++ < 100) {
                    TestClient active = aliceState.yourTurn() ? alice : bobRejoined;
                    var activeState = aliceState.yourTurn() ? aliceState : bobState;
                    if (!activeState.actions().moves().isEmpty()) {
                        MoveView move = activeState.actions().moves().get(0);
                        active.send(msg("PLAY_TILE", null, null, null, null, move.tileId(), move.end()));
                    } else if (activeState.actions().canDraw()) {
                        active.send(msg("DRAW_TILE", null, null, null, null, null, null));
                    } else {
                        active.send(msg("PASS_TURN", null, null, null, null, null, null));
                    }
                    ServerEvent e1 = alice.next();
                    ServerEvent e2 = bobRejoined.next();
                    // If DRAW_TILE triggered ROUND_FINISHED on empty boneyard, drain ROUND_FINISHED too
                    if ("TILE_DRAWN".equals(e1.type()) && "FINISHED".equals(e1.state().phase())) {
                        e1 = alice.await("ROUND_FINISHED");
                        e2 = bobRejoined.await("ROUND_FINISHED");
                    }
                    aliceState = e1.state();
                    bobState = e2.state();
                }
                assertEquals("FINISHED", aliceState.phase());
                assertNotNull(aliceState.round());
                assertNotNull(aliceState.revealedHands());

                bobRejoined.send(msg("LEAVE_ROOM", null, null, null, null, null, null));
                ServerEvent bobLeft = bobRejoined.await("PLAYER_LEFT");
                assertNull(bobLeft.state());
                ServerEvent aliceSawLeave = alice.await("PLAYER_LEFT");
                assertEquals(1, aliceSawLeave.state().players().size());
                assertTrue(aliceSawLeave.state().players().get(0).host());
            }
        }
    }
}
