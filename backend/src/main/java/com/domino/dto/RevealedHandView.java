package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RevealedHandView(String playerId, List<TileView> tiles, int pips) {
}
