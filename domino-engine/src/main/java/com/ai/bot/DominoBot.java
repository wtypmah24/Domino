package com.ai.bot;

import com.domino.game.GameState;

public interface DominoBot {
    void makeTurn(GameState state, String playerId);
}
