package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlacedTileView(int tileId, int leftValue, int rightValue, boolean doublet, String direction) {
}
