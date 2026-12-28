package com.ai.bot;

import com.domino.game.DominoTile;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import com.domino.game.LegalMove;

import java.util.Comparator;
import java.util.List;

public class GreedyMinBot extends AbstractDominoBot {

    public GreedyMinBot(GameEngine engine) {
        super(engine);
    }

    @Override
    protected LegalMove selectMove(GameState state, String playerId, List<LegalMove> moves) {
        List<DominoTile> hand = state.player(playerId).hand();

        return moves.stream()
                .min(Comparator.comparingInt(move -> findTile(hand, move).pips()))
                .orElseThrow();
    }
}