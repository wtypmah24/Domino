package com.ai.bot;

import com.domino.game.DominoTile;
import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameState;
import com.domino.game.LegalMove;

import java.util.Collections;
import java.util.List;

public abstract class AbstractDominoBot implements DominoBot {

    protected final GameEngine engine;

    protected AbstractDominoBot(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public final void makeTurn(GameState state, String playerId) {
        if (state.phase() != GamePhase.PLAYING
                || !state.currentPlayerId().equals(playerId)) {
            return;
        }

        List<LegalMove> moves = drawUntilPlayable(state, playerId);
        if (state.phase() != GamePhase.PLAYING) {
            return;
        }

        if (moves.isEmpty()) {
            engine.pass(state, playerId);
            return;
        }

        LegalMove selected = selectMove(state, playerId, moves);
        engine.play(state, playerId, selected.tileId(), selected.end());
    }

    protected abstract LegalMove selectMove(
            GameState state,
            String playerId,
            List<LegalMove> moves
    );

    protected DominoTile findTile(List<DominoTile> hand, LegalMove move) {
        return hand.stream()
                .filter(tile -> tile.id() == move.tileId())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Tile not found in hand: " + move.tileId()));
    }

    private List<LegalMove> drawUntilPlayable(GameState state, String playerId) {
        List<LegalMove> moves = engine.legalMoves(state, playerId);

        while (moves.isEmpty() && state.boneyardCount() > 0) {
            engine.draw(state, playerId);

            if (state.phase() != GamePhase.PLAYING) {
                return Collections.emptyList();
            }

            moves = engine.legalMoves(state, playerId);
        }

        return moves;
    }
}