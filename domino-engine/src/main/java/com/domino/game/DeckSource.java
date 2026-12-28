package com.domino.game;

import java.util.List;

@FunctionalInterface
public interface DeckSource {

    List<DominoTile> nextDeck();
}
