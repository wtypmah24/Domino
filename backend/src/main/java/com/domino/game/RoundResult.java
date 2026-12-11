package com.domino.game;

import java.util.List;
import java.util.Map;

public record RoundResult(
        RoundEndReason reason,
        List<String> winnerIds,
        boolean tie,
        Map<String, Integer> remainingPips,
        Map<String, Integer> penaltiesAwarded
) {
}
