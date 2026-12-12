package com.domino.game;

public record PlacedTile(int tileId, int leftValue, int rightValue, boolean doublet, ChainDirection direction) {

    public PlacedTile(int tileId, int leftValue, int rightValue, boolean doublet) {
        this(tileId, leftValue, rightValue, doublet, null);
    }
}
