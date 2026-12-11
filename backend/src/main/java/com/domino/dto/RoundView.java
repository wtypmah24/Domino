package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RoundView(
        String reason,
        boolean tie,
        List<String> winnerIds,
        Map<String, Integer> remainingPips,
        Map<String, Integer> pointsAwarded,
        String summary
) {
}
