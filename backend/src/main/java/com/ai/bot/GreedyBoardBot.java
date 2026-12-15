package com.ai.bot;

import com.domino.game.*;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GreedyBoardBot implements DominoBot {

    private final GameEngine engine;

    public GreedyBoardBot(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void makeTurn(GameState state, String playerId) {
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

        // 1. Prefer getting rid of high-value tiles.
        score += tile.pips() * 10;

        // 2. Prefer playing doubles.
        if (tile.isDouble()) {
            score += 8;
        }

        // 3. Preserve flexibility in the remaining hand.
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

        for (int count : valueCounts.values()) {
            if (count > 1) {
                score += (count - 1) * 3;
            }
        }

        // 4. Analyze values already played on the board.
        Map<Integer, Integer> boardCounts = countBoardValues(state);

        // 5. Evaluate the value that will remain open after this move.
        int newOpenValue = getNewOpenValue(state, move, tile);

        if (newOpenValue >= 0) {
            int frequency = boardCounts.getOrDefault(newOpenValue, 0);

            // Prefer values that have appeared more often on the board.
            score += frequency * 4;

            // Prefer keeping tiles with the new open value in our hand.
            int ownCount = valueCounts.getOrDefault(newOpenValue, 0);
            score += ownCount * 6;
        }

        return score;
    }

    private Map<Integer, Integer> countBoardValues(GameState state) {
        Map<Integer, Integer> counts = new HashMap<>();

        for (PlacedTile placed : state.chain()) {
            counts.merge(placed.leftValue(), 1, Integer::sum);
            counts.merge(placed.rightValue(), 1, Integer::sum);
        }

        return counts;
    }

    private int getNewOpenValue(
            GameState state,
            LegalMove move,
            DominoTile tile
    ) {
        if (!state.chainOpen()) {
            return -1;
        }

        if (move.end() == ChainEnd.LEFT) {
            return tile.otherEnd(state.leftEnd());
        }

        return tile.otherEnd(state.rightEnd());
    }
}