package com.ai.simulation;

import com.ai.bot.RandomBot;
import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameState;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
public class GameSimulator {

    public GameSimulator(GameEngine engine) {
    }

    public void playGame(
            GameState state,
            Map<String, RandomBot> bots
    ) {
        log.info("Starting domino game");

        int turn = 0;

        while (state.phase() == GamePhase.PLAYING) {
            turn++;

            String currentPlayerId = state.currentPlayerId();

            RandomBot bot = bots.get(currentPlayerId);

            if (bot == null) {
                log.error("No bot found for player: {}", currentPlayerId);
                throw new IllegalStateException(
                        "No bot found for player: " + currentPlayerId
                );
            }

            log.info(
                    "Turn {}: player {} is making a move",
                    turn,
                    currentPlayerId
            );

            bot.makeTurn(state, currentPlayerId);

            log.info(
                    "Turn {} completed. Next player: {}. Phase: {}",
                    turn,
                    state.currentPlayerId(),
                    state.phase()
            );
        }

        log.info("====================================");
        log.info("GAME FINISHED after {} turns", turn);
        log.info("====================================");
    }
}
