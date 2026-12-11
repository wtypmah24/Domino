package com.domino.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PlayerState {

    private final String id;
    private final List<DominoTile> hand = new ArrayList<>();
    private boolean abandoned;

    PlayerState(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public List<DominoTile> hand() {
        return Collections.unmodifiableList(hand);
    }

    public boolean abandoned() {
        return abandoned;
    }

    public int pips() {
        return hand.stream().mapToInt(DominoTile::pips).sum();
    }

    void add(DominoTile tile) {
        hand.add(tile);
    }

    DominoTile take(int tileId) {
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).id() == tileId) {
                return hand.remove(i);
            }
        }
        throw new GameException(GameErrorCode.TILE_NOT_IN_HAND, "That tile is not in your hand");
    }

    boolean owns(int tileId) {
        return hand.stream().anyMatch(tile -> tile.id() == tileId);
    }

    void abandon() {
        abandoned = true;
    }
}
