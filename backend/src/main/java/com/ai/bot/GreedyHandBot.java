package com.ai.bot;

import com.domino.game.*;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GreedyHandBot implements DominoBot {

    private final GameEngine engine;

    public GreedyHandBot(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void makeTurn(GameState state, String playerId) {
        // Verify that it is our turn.
        if (state.phase() != GamePhase.PLAYING
                || !state.currentPlayerId().equals(playerId)) {
            return;
        }

        List<LegalMove> moves = engine.legalMoves(state, playerId);

        // Draw tiles until we find a legal move or the boneyard is empty.
        while (moves.isEmpty() && state.boneyardCount() > 0) {
            engine.draw(state, playerId);

            if (state.phase() != GamePhase.PLAYING) {
                return;
            }

            moves = engine.legalMoves(state, playerId);
        }

        // No legal moves and nothing to draw.
        if (moves.isEmpty()) {
            engine.pass(state, playerId);
            return;
        }

        LegalMove selected = moves.stream()
                .max(Comparator.comparingInt(move ->
                        evaluateMove(state, playerId, move)
                ))
                .orElseThrow();

        engine.play(
                state,
                playerId,
                selected.tileId(),
                selected.end()
        );
    }

    private int evaluateMove(
            GameState state,
            String playerId,
            LegalMove move
    ) {
        List<DominoTile> hand = state.player(playerId).hand();

        DominoTile tile = hand.stream()
                .filter(t -> t.id() == move.tileId())
                .findFirst()
                .orElseThrow();

        int score = 0;

        // 1. Prefer getting rid of tiles with high pip values.
        score += tile.pips() * 10;

        // 2. Prefer playing doubles because they can be harder to place later.
        if (tile.isDouble()) {
            score += 8;
        }

        // 3. Evaluate the flexibility of the remaining hand.
        Map<Integer, Integer> valueCounts = new HashMap<>();

        for (DominoTile remaining : hand) {
            if (remaining.id() == tile.id()) {
                continue;
            }

            valueCounts.merge(remaining.a(), 1, Integer::sum);

            if (remaining.a() != remaining.b()) {
                valueCounts.merge(remaining.b(), 1, Integer::sum);
            }
        }

        // Reward keeping values that appear on multiple remaining tiles.
        for (int count : valueCounts.values()) {
            if (count > 1) {
                score += (count - 1) * 3;
            }
        }

        return score;
    }
}