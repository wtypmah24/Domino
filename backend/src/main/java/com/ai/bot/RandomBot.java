package com.ai.bot;

import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameState;
import com.domino.game.LegalMove;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Random;

@Slf4j
public class RandomBot implements DominoBot{

    private final GameEngine engine;
    private final Random random;

    public RandomBot(GameEngine engine, Random random) {
        this.engine = engine;
        this.random = random;
    }

    @Override
    public void makeTurn(GameState state, String playerId) {
        // verify if it is indeed our turn now
        if (state.phase() != GamePhase.PLAYING
                || !state.currentPlayerId().equals(playerId)) {
            return;
        }

        log.info("Bot {} is thinking...", playerId);

        List<LegalMove> moves = engine.legalMoves(state, playerId);

        if (moves.isEmpty()) {
            log.info("Bot {} has no legal moves", playerId);
        }

        while (moves.isEmpty() && state.boneyardCount() > 0) {
            log.info(
                    "Bot {} draws a tile. Boneyard: {}",
                    playerId,
                    state.boneyardCount()
            );

            engine.draw(state, playerId);

            if (state.phase() != GamePhase.PLAYING) {
                return;
            }

            moves = engine.legalMoves(state, playerId);
        }

        if (moves.isEmpty()) {
            log.info("Bot {} passes", playerId);
            engine.pass(state, playerId);
            return;
        }

        LegalMove selected = moves.get(random.nextInt(moves.size()));

        log.info(
                "Bot {} plays tile {} on end {}",
                playerId,
                selected.tileId(),
                selected.end()
        );

        engine.play(
                state,
                playerId,
                selected.tileId(),
                selected.end()
        );
    }
}
