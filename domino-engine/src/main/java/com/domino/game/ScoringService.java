package com.domino.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ScoringService {

    public RoundResult score(
            Map<String, Integer> remainingPips,
            RoundEndReason reason,
            List<String> winnerIds,
            GameRules rules
    ) {
        boolean tie = winnerIds.size() != 1;
        Map<String, Integer> awarded = new LinkedHashMap<>();
        for (String playerId : remainingPips.keySet()) {
            awarded.put(playerId, 0);
        }
        if (!tie) {
            String winner = winnerIds.get(0);
            if (rules.scoringMode() == ScoringMode.LOSER_RECORDS_OWN_PIPS) {
                for (Map.Entry<String, Integer> entry : remainingPips.entrySet()) {
                    if (!entry.getKey().equals(winner)) {
                        awarded.put(entry.getKey(), entry.getValue());
                    }
                }
            } else {
                int opponents = 0;
                for (Map.Entry<String, Integer> entry : remainingPips.entrySet()) {
                    if (!entry.getKey().equals(winner)) {
                        opponents += entry.getValue();
                    }
                }
                awarded.put(winner, opponents);
            }
        } else if (rules.tiePolicy() == TiePolicy.ALL_RECORD_OWN_PIPS
                && rules.scoringMode() == ScoringMode.LOSER_RECORDS_OWN_PIPS) {
            awarded.putAll(remainingPips);
        }
        return new RoundResult(
                reason,
                Collections.unmodifiableList(new ArrayList<>(winnerIds)),
                tie,
                Collections.unmodifiableMap(new LinkedHashMap<>(remainingPips)),
                Collections.unmodifiableMap(new LinkedHashMap<>(awarded))
        );
    }
}
