package com.ai.simulation;

import com.ai.bot.DominoBot;
import com.ai.rl.encoding.RoundTracker;
import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameState;
import com.domino.game.RoundResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class GameSimulator {

    private final GameEngine engine;
    private final RoundTracker tracker;
    private final Map<String, Integer> sharedMatchScores;

    public GameSimulator(GameEngine engine) {
        this(engine, new RoundTracker(), new LinkedHashMap<>());
    }

    public GameSimulator(
            GameEngine engine,
            RoundTracker tracker,
            Map<String, Integer> sharedMatchScores
    ) {
        this.engine = engine;
        this.tracker = tracker;
        this.sharedMatchScores = sharedMatchScores;
    }

    public String playGame(GameState state, Map<String, DominoBot> bots) {
        while (state.phase() == GamePhase.PLAYING) {
            String currentPlayerId = state.currentPlayerId();
            DominoBot bot = bots.get(currentPlayerId);

            if (bot == null) {
                throw new IllegalStateException("No bot found for player: " + currentPlayerId);
            }

            boolean wasOpen = state.chainOpen();
            int prevChainSize = state.chain().size();
            int prevLeft = state.leftEnd();
            int prevRight = state.rightEnd();

            bot.makeTurn(state, currentPlayerId);

            if (wasOpen && state.chain().size() == prevChainSize) {
                tracker.recordPass(currentPlayerId, prevLeft, prevRight);
            }
        }
        return state.result().winnerIds().getFirst();
    }

    public String playSet(
            List<String> players,
            Map<String, DominoBot> bots,
            Random random,
            int targetScore
    ) {
        sharedMatchScores.clear();
        players.forEach(player -> sharedMatchScores.put(player, 0));

        while (sharedMatchScores.values().stream().noneMatch(score -> score >= targetScore)) {
            tracker.reset(players);
            GameState state = engine.start(players, random);
            playGame(state, bots);

            RoundResult result = state.result();
            result.penaltiesAwarded().forEach((player, points) ->
                    sharedMatchScores.merge(player, points, Integer::sum)
            );
        }

        return sharedMatchScores.entrySet().stream()
                .filter(entry -> entry.getValue() >= targetScore)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }
}