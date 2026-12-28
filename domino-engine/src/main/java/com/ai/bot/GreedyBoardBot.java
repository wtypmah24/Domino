package com.ai.bot;

import com.domino.game.ChainEnd;
import com.domino.game.DominoTile;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import com.domino.game.LegalMove;
import com.domino.game.PlacedTile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GreedyBoardBot extends GreedyHandBot {

    private static final int BOARD_FREQUENCY_WEIGHT = 4;
    private static final int OWN_OPEN_VALUE_WEIGHT = 6;

    public GreedyBoardBot(GameEngine engine) {
        super(engine);
    }

    @Override
    protected int evaluateMove(GameState state, List<DominoTile> hand, LegalMove move) {
        DominoTile tile = findTile(hand, move);
        Map<Integer, Integer> remainingValueCounts = countRemainingValues(hand, tile);

        return scoreHand(tile, remainingValueCounts)
                + scoreBoard(state, move, tile, remainingValueCounts);
    }

    private int scoreBoard(
            GameState state,
            LegalMove move,
            DominoTile tile,
            Map<Integer, Integer> remainingValueCounts
    ) {
        int newOpenValue = getNewOpenValue(state, move, tile);
        if (newOpenValue < 0) {
            return 0;
        }

        Map<Integer, Integer> boardCounts = countBoardValues(state);
        int frequency = boardCounts.getOrDefault(newOpenValue, 0);
        int ownCount = remainingValueCounts.getOrDefault(newOpenValue, 0);

        return frequency * BOARD_FREQUENCY_WEIGHT + ownCount * OWN_OPEN_VALUE_WEIGHT;
    }

    private Map<Integer, Integer> countBoardValues(GameState state) {
        Map<Integer, Integer> counts = new HashMap<>();

        for (PlacedTile placed : state.chain()) {
            counts.merge(placed.leftValue(), 1, Integer::sum);
            counts.merge(placed.rightValue(), 1, Integer::sum);
        }

        return counts;
    }

    private int getNewOpenValue(GameState state, LegalMove move, DominoTile tile) {
        if (!state.chainOpen()) {
            return -1;
        }

        int targetEnd = (move.end() == ChainEnd.LEFT) ? state.leftEnd() : state.rightEnd();
        return tile.otherEnd(targetEnd);
    }
}