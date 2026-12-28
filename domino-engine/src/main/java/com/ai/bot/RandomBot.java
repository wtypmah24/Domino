package com.ai.bot;

import com.domino.game.GameEngine;
import com.domino.game.GameState;
import com.domino.game.LegalMove;

import java.util.List;
import java.util.Random;

public class RandomBot extends AbstractDominoBot {

    private final Random random;

    public RandomBot(GameEngine engine, Random random) {
        super(engine);
        this.random = random;
    }

    @Override
    protected LegalMove selectMove(GameState state, String playerId, List<LegalMove> moves) {
        return moves.get(random.nextInt(moves.size()));
    }
}