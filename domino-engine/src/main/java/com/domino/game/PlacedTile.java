package com.domino.game;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public final class PlacedTile {

    private final int tileId;
    private final int leftValue;
    private final int rightValue;
    private final boolean doublet;
    private final ChainDirection direction;

    @JsonCreator
    public PlacedTile(
            @JsonProperty("tileId") int tileId,
            @JsonProperty("leftValue") int leftValue,
            @JsonProperty("rightValue") int rightValue,
            @JsonProperty("doublet") boolean doublet,
            @JsonProperty("direction") ChainDirection direction
    ) {
        this.tileId = tileId;
        this.leftValue = leftValue;
        this.rightValue = rightValue;
        this.doublet = doublet;
        this.direction = direction;
    }

    public PlacedTile(int tileId, int leftValue, int rightValue, boolean doublet) {
        this(tileId, leftValue, rightValue, doublet, null);
    }

    public int getTileId() {
        return tileId;
    }

    public int getLeftValue() {
        return leftValue;
    }

    public int getRightValue() {
        return rightValue;
    }

    public boolean isDoublet() {
        return doublet;
    }

    public ChainDirection getDirection() {
        return direction;
    }

    public int tileId() {
        return tileId;
    }

    public int leftValue() {
        return leftValue;
    }

    public int rightValue() {
        return rightValue;
    }

    public boolean doublet() {
        return doublet;
    }

    public ChainDirection direction() {
        return direction;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlacedTile that)) return false;
        return tileId == that.tileId
                && leftValue == that.leftValue
                && rightValue == that.rightValue
                && doublet == that.doublet
                && direction == that.direction;
    }

    @Override
    public int hashCode() {
        return Objects.hash(tileId, leftValue, rightValue, doublet, direction);
    }

    @Override
    public String toString() {
        return "PlacedTile{tileId=" + tileId + ", leftValue=" + leftValue
                + ", rightValue=" + rightValue + ", doublet=" + doublet
                + ", direction=" + direction + "}";
    }
}
