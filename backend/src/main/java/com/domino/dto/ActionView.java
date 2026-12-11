package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ActionView(boolean canStart, boolean canDraw, boolean canPass, List<MoveView> moves) {
}
