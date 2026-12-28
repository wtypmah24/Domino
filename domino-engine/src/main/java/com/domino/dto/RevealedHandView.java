package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class RevealedHandView {

    private final String playerId;
    private final List<TileView> tiles;
    private final int pips;

    @JsonCreator
    public RevealedHandView(
            @JsonProperty("playerId") String playerId,
            @JsonProperty("tiles") List<TileView> tiles,
            @JsonProperty("pips") int pips
    ) {
        this.playerId = playerId;
        this.tiles = tiles == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(tiles));
        this.pips = pips;
    }

    public String getPlayerId() {
        return playerId;
    }

    public List<TileView> getTiles() {
        return tiles;
    }

    public int getPips() {
        return pips;
    }

    public String playerId() {
        return playerId;
    }

    public List<TileView> tiles() {
        return tiles;
    }

    public int pips() {
        return pips;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RevealedHandView that)) return false;
        return pips == that.pips
                && Objects.equals(playerId, that.playerId)
                && Objects.equals(tiles, that.tiles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId, tiles, pips);
    }

    @Override
    public String toString() {
        return "RevealedHandView{playerId='" + playerId + "', tiles=" + tiles + ", pips=" + pips + "}";
    }
}
