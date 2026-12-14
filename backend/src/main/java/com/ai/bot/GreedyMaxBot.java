package com.ai.bot;

import com.domino.game.*;

import java.util.Comparator;
import java.util.List;

public class GreedyMaxBot implements DominoBot {

    private final GameEngine engine;

    public GreedyMaxBot(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void makeTurn(GameState state, String playerId) {
        // verify if it is indeed our turn now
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

        // Highest legal tile
        LegalMove selected = moves.stream()
                .max(Comparator.comparingInt(move ->
                        state.player(playerId)
                                .hand()
                                .stream()
                                .filter(tile -> tile.id() == move.tileId())
                                .findFirst()
                                .orElseThrow()
                                .pips()
                ))
                .orElseThrow();
        engine.play(
                state,
                playerId,
                selected.tileId(),
                selected.end()
        );
    }
}
