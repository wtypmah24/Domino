package com.ai.simulation;

import com.ai.bot.DominoBot;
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

    public GameSimulator(GameEngine engine) {
        this.engine = engine;
    }

    public String playGame(GameState state, Map<String, DominoBot> bots) {
        while (state.phase() == GamePhase.PLAYING) {
            String currentPlayerId = state.currentPlayerId();
            DominoBot bot = bots.get(currentPlayerId);

            if (bot == null) {
                throw new IllegalStateException("No bot found for player: " + currentPlayerId);
            }

            bot.makeTurn(state, currentPlayerId);
        }

        return state.result().winnerIds().getFirst();
    }

    public String playSet(
            List<String> players,
            Map<String, DominoBot> bots,
            Random random,
            int targetScore
    ) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        players.forEach(player -> scores.put(player, 0));

        while (scores.values().stream().noneMatch(score -> score >= targetScore)) {
            GameState state = engine.start(players, random);
            playGame(state, bots);

            RoundResult result = state.result();
            result.penaltiesAwarded().forEach((player, points) ->
                    scores.merge(player, points, Integer::sum)
            );
        }

        return scores.entrySet().stream()
                .filter(entry -> entry.getValue() >= targetScore)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }
}