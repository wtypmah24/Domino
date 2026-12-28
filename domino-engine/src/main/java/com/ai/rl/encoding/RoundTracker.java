package com.ai.rl.encoding;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RoundTracker {

    private static final int NUM_SUITS = 7;

    private final Map<String, boolean[]> knocksByPlayer = new HashMap<>();

    public void reset(List<String> playerIds) {
        knocksByPlayer.clear();
        for (String id : playerIds) {
            knocksByPlayer.put(id, new boolean[NUM_SUITS]);
        }
    }

    public void recordPass(String playerId, int leftEnd, int rightEnd) {
        boolean[] knocks = knocksByPlayer.computeIfAbsent(playerId, ignored -> new boolean[NUM_SUITS]);
        if (leftEnd >= 0 && leftEnd < NUM_SUITS) {
            knocks[leftEnd] = true;
        }
        if (rightEnd >= 0 && rightEnd < NUM_SUITS) {
            knocks[rightEnd] = true;
        }
    }

    public boolean hasKnocked(String playerId, int suit) {
        boolean[] knocks = knocksByPlayer.get(playerId);
        return knocks != null && suit >= 0 && suit < NUM_SUITS && knocks[suit];
    }
}