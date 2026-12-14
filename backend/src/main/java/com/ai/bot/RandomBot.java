package com.ai.bot;

import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameState;
import com.domino.game.LegalMove;

import java.util.List;
import java.util.Random;


public class RandomBot implements DominoBot {

    private final GameEngine engine;
    private final Random random;

    public RandomBot(GameEngine engine, Random random) {
        this.engine = engine;
        this.random = random;
    }

    @Override
    public void makeTurn(GameState state, String playerId) {
        // Verify if it is indeed our turn now
        if (state.phase() != GamePhase.PLAYING
                || !state.currentPlayerId().equals(playerId)) {
            return;
        }

        List<LegalMove> moves = engine.legalMoves(state, playerId);

        while (moves.isEmpty() && state.boneyardCount() > 0) {
            engine.draw(state, playerId);

            if (state.phase() != GamePhase.PLAYING) {
                return;
            }

            moves = engine.legalMoves(state, playerId);
        }

        if (moves.isEmpty()) {
            engine.pass(state, playerId);
            return;
        }

        LegalMove selected = moves.get(random.nextInt(moves.size()));

        engine.play(
                state,
                playerId,
                selected.tileId(),
                selected.end()
        );
    }
}
