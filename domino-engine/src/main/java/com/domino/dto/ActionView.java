package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class ActionView {

    private final boolean canStart;
    private final boolean canDraw;
    private final boolean canPass;
    private final List<MoveView> moves;

    @JsonCreator
    public ActionView(
            @JsonProperty("canStart") boolean canStart,
            @JsonProperty("canDraw") boolean canDraw,
            @JsonProperty("canPass") boolean canPass,
            @JsonProperty("moves") List<MoveView> moves
    ) {
        this.canStart = canStart;
        this.canDraw = canDraw;
        this.canPass = canPass;
        this.moves = moves == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(moves));
    }

    public boolean isCanStart() {
        return canStart;
    }

    public boolean isCanDraw() {
        return canDraw;
    }

    public boolean isCanPass() {
        return canPass;
    }

    public List<MoveView> getMoves() {
        return moves;
    }

    public boolean canStart() {
        return canStart;
    }

    public boolean canDraw() {
        return canDraw;
    }

    public boolean canPass() {
        return canPass;
    }

    public List<MoveView> moves() {
        return moves;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ActionView that)) return false;
        return canStart == that.canStart
                && canDraw == that.canDraw
                && canPass == that.canPass
                && Objects.equals(moves, that.moves);
    }

    @Override
    public int hashCode() {
        return Objects.hash(canStart, canDraw, canPass, moves);
    }

    @Override
    public String toString() {
        return "ActionView{canStart=" + canStart + ", canDraw=" + canDraw
                + ", canPass=" + canPass + ", moves=" + moves + "}";
    }
}
