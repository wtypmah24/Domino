package com.domino.game;

import com.ai.bot.DominoBot;
import com.ai.bot.GreedyBoardBot;
import com.ai.bot.GreedyHandBot;
import com.ai.bot.GreedyMaxBot;
import com.ai.bot.GreedyMinBot;
import com.ai.bot.RandomBot;
import com.ai.rl.encoding.PlayerObservation;
import com.ai.rl.encoding.RoundTracker;
import com.ai.rl.training.TransitionStep;
import com.domino.dto.ActionView;
import com.domino.dto.ClientMessage;
import com.domino.dto.GameView;
import com.domino.dto.MoveView;
import com.domino.dto.PlacedTileView;
import com.domino.dto.PlayerView;
import com.domino.dto.RevealedHandView;
import com.domino.dto.RoundView;
import com.domino.dto.ServerEvent;
import com.domino.dto.TileView;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DominoEngineSerializationTest {

    @Test
    void noSerializedEngineOrDtoClassesAreJavaRecords() {
        List<Class<?>> classes = Arrays.asList(
                ActionView.class,
                ClientMessage.class,
                GameView.class,
                MoveView.class,
                PlacedTileView.class,
                PlayerView.class,
                RevealedHandView.class,
                RoundView.class,
                ServerEvent.class,
                TileView.class,
                DominoTile.class,
                PlacedTile.class,
                LegalMove.class,
                GameRules.class,
                RoundResult.class,
                PlayerObservation.class,
                TransitionStep.class
        );
        for (Class<?> cls : classes) {
            assertFalse(cls.isRecord(), cls.getName() + " must not be a Java record for Android/D8 safety");
        }
    }

    @Test
    void allDtosAndModelsRoundTripThroughSharedObjectMapper() throws Exception {
        ObjectMapper mapper = GameEngine.createObjectMapper();

        // ClientMessage
        ClientMessage cm = new ClientMessage("PLAY_TILE", "Alice", "ABC123", 4, "tok-1", 12, "LEFT", "UP", Boolean.TRUE, "BETA_PLUS", "p1");
        String cmJson = mapper.writeValueAsString(cm);
        assertEquals(cm, mapper.readValue(cmJson, ClientMessage.class));

        // TileView & DominoTile (verify no extra "double" property on DominoTile)
        TileView tv = new TileView(27, 6, 6);
        assertEquals(tv, mapper.readValue(mapper.writeValueAsString(tv), TileView.class));
        DominoTile dt = TileSet.byEnds(5, 6);
        JsonNode dtNode = mapper.readTree(mapper.writeValueAsString(dt));
        assertFalse(dtNode.has("double"), "DominoTile must not emit extra 'double' JSON field");
        assertEquals(dt, mapper.readValue(dtNode.toString(), DominoTile.class));

        // PlacedTile, PlacedTileView, LegalMove, MoveView
        PlacedTile pt = new PlacedTile(27, 6, 6, true, ChainDirection.ANCHOR);
        assertEquals(pt, mapper.readValue(mapper.writeValueAsString(pt), PlacedTile.class));
        PlacedTileView ptv = new PlacedTileView(27, 6, 6, true, "ANCHOR");
        assertEquals(ptv, mapper.readValue(mapper.writeValueAsString(ptv), PlacedTileView.class));
        LegalMove lm = new LegalMove(27, ChainEnd.RIGHT);
        assertEquals(lm, mapper.readValue(mapper.writeValueAsString(lm), LegalMove.class));
        MoveView mv = new MoveView(27, "RIGHT");
        assertEquals(mv, mapper.readValue(mapper.writeValueAsString(mv), MoveView.class));

        // GameRules & RoundResult
        GameRules rules = GameRules.defaultKozel();
        assertEquals(rules, mapper.readValue(mapper.writeValueAsString(rules), GameRules.class));
        Map<String, Integer> pips = new LinkedHashMap<>();
        pips.put("p1", 0);
        pips.put("p2", 14);
        Map<String, Integer> penalties = new LinkedHashMap<>();
        penalties.put("p1", 0);
        penalties.put("p2", 14);
        RoundResult result = new RoundResult(RoundEndReason.EMPTY_HAND, Collections.singletonList("p1"), false, pips, penalties);
        assertEquals(result, mapper.readValue(mapper.writeValueAsString(result), RoundResult.class));

        // ActionView, PlayerView, RevealedHandView, RoundView, GameView, ServerEvent
        ActionView av = new ActionView(false, false, false, Collections.singletonList(mv));
        PlayerView pv = new PlayerView("p1", "Alice", 0, true, true, false, 5, 0, false, null);
        JsonNode pvNode = mapper.readTree(mapper.writeValueAsString(pv));
        assertFalse(pvNode.has("botTier"), "NON_NULL inclusion must omit null botTier");
        RevealedHandView rhv = new RevealedHandView("p2", Collections.singletonList(tv), 12);
        RoundView rv = new RoundView("EMPTY_HAND", false, Collections.singletonList("p1"), pips, penalties, "Alice won!");
        GameView gv = new GameView(
                "FINISHED", "ABC123", "p1", true, 4, 2, 0,
                5, 6, "LEFT", "RIGHT", false, false,
                null, false, false, "Alice won!",
                "LOSER_RECORDS_OWN_PIPS", 101, true, false, Collections.emptyList(),
                Collections.singletonList(pv),
                Collections.singletonList(tv),
                Collections.singletonList(ptv),
                av, rv, Collections.singletonList(rhv)
        );
        ServerEvent se = ServerEvent.withRejoinToken("ROUND_FINISHED", "secret-tok", "p1", gv);
        String seJson = mapper.writeValueAsString(se);
        JsonNode seNode = mapper.readTree(seJson);
        assertEquals("ROUND_FINISHED", seNode.get("type").asText());
        assertEquals("secret-tok", seNode.get("rejoinToken").asText());
        assertFalse(seNode.has("code"));
        assertEquals(se, mapper.readValue(seJson, ServerEvent.class));
    }

    @Test
    void fullFourPlayerBotGameAndPlayerObservationSerialization() {
        GameEngine engine = new GameEngine(GameRules.defaultKozel(), new ScoringService());
        Random rng = new Random(2026L);
        List<String> ids = Arrays.asList("b1", "b2", "b3", "b4");
        Map<String, DominoBot> bots = new LinkedHashMap<>();
        bots.put("b1", new GreedyBoardBot(engine));
        bots.put("b2", new GreedyHandBot(engine));
        bots.put("b3", new GreedyMaxBot(engine));
        bots.put("b4", new RandomBot(engine, rng));

        RoundTracker tracker = new RoundTracker();
        tracker.reset(ids);
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (String id : ids) {
            scores.put(id, 0);
        }

        GameState state = engine.start(ids, rng);
        ObjectMapper mapper = GameEngine.createObjectMapper();
        int guard = 0;
        while (state.phase() == GamePhase.PLAYING && guard++ < 200) {
            String active = state.currentPlayerId();
            PlayerObservation obs = PlayerObservation.from(state, active, tracker, scores);
            // Spot-check PlayerObservation round-trip
            if (guard == 5) {
                try {
                    String json = mapper.writeValueAsString(obs);
                    PlayerObservation restored = mapper.readValue(json, PlayerObservation.class);
                    assertEquals(obs, restored);
                } catch (Exception e) {
                    throw new AssertionError("PlayerObservation round-trip failed", e);
                }
            }
            bots.get(active).makeTurn(state, active);
        }
        assertEquals(GamePhase.FINISHED, state.phase());
        assertNotNull(state.result());
        assertTrue(state.result().winnerIds().size() >= 1);
    }

    @Test
    void greedyMinBotCompletesTwoPlayerRound() {
        GameEngine engine = new GameEngine(GameRules.defaultKozel(), new ScoringService());
        Random rng = new Random(99L);
        List<String> ids = Arrays.asList("p1", "p2");
        Map<String, DominoBot> bots = new LinkedHashMap<>();
        bots.put("p1", new GreedyMinBot(engine));
        bots.put("p2", new GreedyBoardBot(engine));
        GameState state = engine.start(ids, rng);
        int guard = 0;
        while (state.phase() == GamePhase.PLAYING && guard++ < 200) {
            bots.get(state.currentPlayerId()).makeTurn(state, state.currentPlayerId());
        }
        assertEquals(GamePhase.FINISHED, state.phase());
        assertNotNull(state.result());
    }
}
