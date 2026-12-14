package com.ai.simulation;

import com.ai.bot.DominoBot;
import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameState;

import java.util.Map;

public class GameSimulator {

    public GameSimulator(GameEngine engine) {
    }

    public String playGame(
            GameState state,
            Map<String, DominoBot> bots
    ) {
        while (state.phase() == GamePhase.PLAYING) {

            String currentPlayerId = state.currentPlayerId();

            DominoBot bot = bots.get(currentPlayerId);

            if (bot == null) {
                throw new IllegalStateException(
                        "No bot found for player: " + currentPlayerId
                );
            }

            bot.makeTurn(state, currentPlayerId);
        }
        return state.result().winnerIds().getFirst();
    }
}