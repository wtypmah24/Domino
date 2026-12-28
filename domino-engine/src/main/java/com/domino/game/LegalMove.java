package com.domino.game;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public final class LegalMove {

    private final int tileId;
    private final ChainEnd end;

    @JsonCreator
    public LegalMove(
            @JsonProperty("tileId") int tileId,
            @JsonProperty("end") ChainEnd end
    ) {
        this.tileId = tileId;
        this.end = end;
    }

    public int getTileId() {
        return tileId;
    }

    public ChainEnd getEnd() {
        return end;
    }

    public int tileId() {
        return tileId;
    }

    public ChainEnd end() {
        return end;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LegalMove that)) return false;
        return tileId == that.tileId && end == that.end;
    }

    @Override
    public int hashCode() {
        return Objects.hash(tileId, end);
    }

    @Override
    public String toString() {
        return "LegalMove{tileId=" + tileId + ", end=" + end + "}";
    }
}
