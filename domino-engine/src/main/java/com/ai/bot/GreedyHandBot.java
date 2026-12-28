package com.ai.bot;

import com.domino.game.DominoTile;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import com.domino.game.LegalMove;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GreedyHandBot extends AbstractDominoBot {

    private static final int PIPS_WEIGHT = 10;
    private static final int DOUBLE_BONUS = 8;
    private static final int REPEATED_VALUE_BONUS = 3;

    public GreedyHandBot(GameEngine engine) {
        super(engine);
    }

    @Override
    protected LegalMove selectMove(GameState state, String playerId, List<LegalMove> moves) {
        List<DominoTile> hand = state.player(playerId).hand();

        return moves.stream()
                .max(Comparator.comparingInt(move -> evaluateMove(state, hand, move)))
                .orElseThrow();
    }

    protected int evaluateMove(GameState state, List<DominoTile> hand, LegalMove move) {
        DominoTile tile = findTile(hand, move);
        Map<Integer, Integer> remainingValueCounts = countRemainingValues(hand, tile);
        return scoreHand(tile, remainingValueCounts);
    }

    protected int scoreHand(DominoTile playedTile, Map<Integer, Integer> remainingValueCounts) {
        int score = playedTile.pips() * PIPS_WEIGHT;

        if (playedTile.isDouble()) {
            score += DOUBLE_BONUS;
        }

        for (int count : remainingValueCounts.values()) {
            if (count > 1) {
                score += (count - 1) * REPEATED_VALUE_BONUS;
            }
        }

        return score;
    }

    protected Map<Integer, Integer> countRemainingValues(List<DominoTile> hand, DominoTile excludedTile) {
        Map<Integer, Integer> valueCounts = new HashMap<>();

        for (DominoTile remaining : hand) {
            if (remaining.id() == excludedTile.id()) {
                continue;
            }

            valueCounts.merge(remaining.a(), 1, Integer::sum);
            if (remaining.a() != remaining.b()) {
                valueCounts.merge(remaining.b(), 1, Integer::sum);
            }
        }

        return valueCounts;
    }
}