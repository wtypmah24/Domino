package com.domino.realtime;

import com.domino.config.DominoProperties;
import com.domino.dto.ClientMessage;
import com.domino.dto.MoveView;
import com.domino.dto.ServerEvent;
import com.domino.game.GameEngine;
import com.domino.game.ScoringService;
import com.domino.room.RoomCodeGenerator;
import com.domino.room.RoomManager;
import com.domino.security.RateLimiter;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomServiceTest {

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-11T12:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }

        void advanceSeconds(long seconds) {
            now = now.plusSeconds(seconds);
        }
    }

    private static final class FakeConnection implements ClientConnection {
        private final String id;
        private final List<ServerEvent> events = new ArrayList<>();
        private boolean open = true;

        FakeConnection(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public void send(ServerEvent event) {
            events.add(event);
        }

        @Override
        public void close(int code, String reason) {
            open = false;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        ServerEvent last() {
            return events.get(events.size() - 1);
        }
    }

    private static RoomService newService(MutableClock clock, DominoProperties props) {
        RoomManager roomManager = new RoomManager(new RoomCodeGenerator(), props.getMaxRooms());
        GameEngine engine = new GameEngine(props.toRules(), new ScoringService());
        RateLimiter limiter = new RateLimiter(100, 5000);
        return new RoomService(roomManager, engine, limiter, props, clock, new Random(7L));
    }

    private static ClientMessage msg(String type, String nickname, String roomCode, Integer maxPlayers, String token, Integer tileId, String end) {
        return new ClientMessage(type, nickname, roomCode, maxPlayers, token, tileId, end);
    }

    @Test
    void roomLifecycleCapacityAndPrivacyProtection() {
        MutableClock clock = new MutableClock();
        DominoProperties props = new DominoProperties();
        RoomService service = newService(clock, props);

        FakeConnection alice = new FakeConnection("c1");
        FakeConnection bob = new FakeConnection("c2");
        FakeConnection charlie = new FakeConnection("c3");

        service.handle(alice, msg("CREATE_ROOM", "Alice", null, 2, null, null, null));
        ServerEvent created = alice.last();
        assertEquals("ROOM_CREATED", created.type());
        String roomCode = created.state().roomCode();
        String aliceToken = created.rejoinToken();
        assertNotNull(aliceToken);
        assertTrue(created.state().youAreHost());

        // Non-host cannot start even before 2 players, and host cannot start solo
        service.handle(alice, msg("START_GAME", null, null, null, null, null, null));
        assertEquals("ERROR", alice.last().type());
        assertEquals("NOT_ENOUGH_PLAYERS", alice.last().code());

        service.handle(bob, msg("JOIN_ROOM", "Bob", roomCode, null, null, null, null));
        assertEquals("PLAYER_JOINED", bob.last().type());
        assertNotNull(bob.last().rejoinToken());
        assertNotEquals(aliceToken, bob.last().rejoinToken());
        // Alice must NOT receive Bob's rejoinToken
        assertEquals("PLAYER_JOINED", alice.last().type());
        assertNull(alice.last().rejoinToken());

        // 3rd player rejected because room capacity is 2
        service.handle(charlie, msg("JOIN_ROOM", "Charlie", roomCode, null, null, null, null));
        assertEquals("ERROR", charlie.last().type());
        assertEquals("ROOM_FULL", charlie.last().code());

        // Bob (non-host) cannot start game
        service.handle(bob, msg("START_GAME", null, null, null, null, null, null));
        assertEquals("ERROR", bob.last().type());
        assertEquals("NOT_HOST", bob.last().code());

        // Host starts game
        service.handle(alice, msg("START_GAME", null, null, null, null, null, null));
        assertEquals("GAME_STARTED", alice.last().type());
        assertEquals("GAME_STARTED", bob.last().type());
        assertEquals(7, alice.last().state().yourHand().size());
        assertEquals(7, bob.last().state().yourHand().size());
        assertNull(alice.last().state().revealedHands());
        assertNull(bob.last().state().revealedHands());
        assertNotEquals(alice.last().state().yourHand(), bob.last().state().yourHand());
    }

    @Test
    void disconnectPausesTurnWithoutLeakingHandAndReconnectRestoresIt() {
        MutableClock clock = new MutableClock();
        DominoProperties props = new DominoProperties();
        RoomService service = newService(clock, props);

        FakeConnection alice = new FakeConnection("c1");
        FakeConnection bob = new FakeConnection("c2");

        service.handle(alice, msg("CREATE_ROOM", "Alice", null, 2, null, null, null));
        String roomCode = alice.last().state().roomCode();
        String aliceToken = alice.last().rejoinToken();

        service.handle(bob, msg("JOIN_ROOM", "Bob", roomCode, null, null, null, null));
        String bobToken = bob.last().rejoinToken();

        service.handle(alice, msg("START_GAME", null, null, null, null, null, null));
        String currentId = alice.last().state().currentPlayerId();
        boolean aliceFirst = currentId.equals(alice.last().state().yourPlayerId());
        FakeConnection active = aliceFirst ? alice : bob;
        FakeConnection waiting = aliceFirst ? bob : alice;
        String activeToken = aliceFirst ? aliceToken : bobToken;
        var expectedHand = active.last().state().yourHand();

        // Active player disconnects
        service.onDisconnect(active);
        assertEquals("PLAYER_DISCONNECTED", waiting.last().type());
        assertTrue(waiting.last().state().turnPaused());
        assertNull(waiting.last().state().revealedHands());

        // Wrong token fails
        FakeConnection intruder = new FakeConnection("c-intruder");
        service.handle(intruder, msg("RECONNECT", null, roomCode, null, "wrong-token", null, null));
        assertEquals("ERROR", intruder.last().type());
        assertEquals("RECONNECT_FAILED", intruder.last().code());

        // Valid token reconnects and restores exact hand & unpauses turn
        FakeConnection resumed = new FakeConnection("c-resumed");
        service.handle(resumed, msg("RECONNECT", null, roomCode, null, activeToken, null, null));
        assertEquals("PLAYER_RECONNECTED", resumed.last().type());
        assertEquals(activeToken, resumed.last().rejoinToken());
        assertEquals(expectedHand, resumed.last().state().yourHand());
        assertFalse(resumed.last().state().turnPaused());
        assertTrue(resumed.last().state().yourTurn());

        // Waiting player does not receive active player's rejoinToken
        assertEquals("PLAYER_RECONNECTED", waiting.last().type());
        assertNull(waiting.last().rejoinToken());
    }

    @Test
    void fullRoundPlaysToCompletionAndAppliesGoatScoring() {
        MutableClock clock = new MutableClock();
        DominoProperties props = new DominoProperties();
        props.getRules().setGoatThreshold(1); // First penalty makes loser the goat
        RoomService service = newService(clock, props);

        FakeConnection alice = new FakeConnection("c1");
        FakeConnection bob = new FakeConnection("c2");

        service.handle(alice, msg("CREATE_ROOM", "Alice", null, 2, null, null, null));
        String roomCode = alice.last().state().roomCode();
        service.handle(bob, msg("JOIN_ROOM", "Bob", roomCode, null, null, null, null));
        service.handle(alice, msg("START_GAME", null, null, null, null, null, null));

        int steps = 0;
        while (!"FINISHED".equals(alice.last().state().phase()) && steps++ < 100) {
            var aliceState = alice.last().state();
            var bobState = bob.last().state();
            FakeConnection actor = aliceState.yourTurn() ? alice : bob;
            var actorState = aliceState.yourTurn() ? aliceState : bobState;
            if (!actorState.actions().moves().isEmpty()) {
                MoveView move = actorState.actions().moves().get(0);
                service.handle(actor, msg("PLAY_TILE", null, null, null, null, move.tileId(), move.end()));
            } else if (actorState.actions().canDraw()) {
                service.handle(actor, msg("DRAW_TILE", null, null, null, null, null, null));
                // Verify drawnTile is only sent to actor
                FakeConnection other = actor == alice ? bob : alice;
                assertNotNull(actor.events.stream().filter(e -> "TILE_DRAWN".equals(e.type())).reduce((a, b) -> b).orElseThrow().drawnTile());
                assertNull(other.events.stream().filter(e -> "TILE_DRAWN".equals(e.type())).reduce((a, b) -> b).orElseThrow().drawnTile());
            } else if (actorState.actions().canPass()) {
                service.handle(actor, msg("PASS_TURN", null, null, null, null, null, null));
            }
        }

        assertEquals("FINISHED", alice.last().state().phase());
        assertEquals("ROUND_FINISHED", alice.last().type());
        assertNotNull(alice.last().state().round());
        assertNotNull(alice.last().state().revealedHands());
        assertTrue(alice.last().state().matchOver());
        assertFalse(alice.last().state().goatPlayerIds().isEmpty());

        // Host can start a fresh match after matchOver, resetting points
        service.handle(alice, msg("START_GAME", null, null, null, null, null, null));
        assertEquals("GAME_STARTED", alice.last().type());
        assertFalse(alice.last().state().matchOver());
        assertTrue(alice.last().state().players().stream().allMatch(p -> p.matchPoints() == 0));
    }

    @Test
    void awayGraceTimeoutAbandonsDisconnectedPlayer() {
        MutableClock clock = new MutableClock();
        DominoProperties props = new DominoProperties();
        props.setAwayGraceSeconds(30);
        RoomService service = newService(clock, props);

        FakeConnection alice = new FakeConnection("c1");
        FakeConnection bob = new FakeConnection("c2");

        service.handle(alice, msg("CREATE_ROOM", "Alice", null, 2, null, null, null));
        String roomCode = alice.last().state().roomCode();
        service.handle(bob, msg("JOIN_ROOM", "Bob", roomCode, null, null, null, null));
        service.handle(alice, msg("START_GAME", null, null, null, null, null, null));

        service.onDisconnect(bob);
        clock.advanceSeconds(31);
        service.sweepExpired();

        assertTrue(alice.last().state().players().stream()
                .filter(p -> p.nickname().equals("Bob"))
                .findFirst()
                .orElseThrow()
                .abandoned());
    }
}
