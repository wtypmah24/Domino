package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class MoveView {

    private final int tileId;
    private final String end;

    @JsonCreator
    public MoveView(
            @JsonProperty("tileId") int tileId,
            @JsonProperty("end") String end
    ) {
        this.tileId = tileId;
        this.end = end;
    }

    public int getTileId() {
        return tileId;
    }

    public String getEnd() {
        return end;
    }

    public int tileId() {
        return tileId;
    }

    public String end() {
        return end;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MoveView that)) return false;
        return tileId == that.tileId && Objects.equals(end, that.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tileId, end);
    }

    @Override
    public String toString() {
        return "MoveView{tileId=" + tileId + ", end='" + end + "'}";
    }
}
