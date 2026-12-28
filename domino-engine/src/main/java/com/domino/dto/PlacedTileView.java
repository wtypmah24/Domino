package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class PlacedTileView {

    private final int tileId;
    private final int leftValue;
    private final int rightValue;
    private final boolean doublet;
    private final String direction;

    @JsonCreator
    public PlacedTileView(
            @JsonProperty("tileId") int tileId,
            @JsonProperty("leftValue") int leftValue,
            @JsonProperty("rightValue") int rightValue,
            @JsonProperty("doublet") boolean doublet,
            @JsonProperty("direction") String direction
    ) {
        this.tileId = tileId;
        this.leftValue = leftValue;
        this.rightValue = rightValue;
        this.doublet = doublet;
        this.direction = direction;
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

    public String getDirection() {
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

    public String direction() {
        return direction;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlacedTileView that)) return false;
        return tileId == that.tileId
                && leftValue == that.leftValue
                && rightValue == that.rightValue
                && doublet == that.doublet
                && Objects.equals(direction, that.direction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tileId, leftValue, rightValue, doublet, direction);
    }

    @Override
    public String toString() {
        return "PlacedTileView{tileId=" + tileId + ", left=" + leftValue
                + ", right=" + rightValue + ", doublet=" + doublet
                + ", direction='" + direction + "'}";
    }
}
