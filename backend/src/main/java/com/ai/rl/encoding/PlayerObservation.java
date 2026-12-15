package com.ai.rl.encoding;

import com.domino.game.DominoTile;
import com.domino.game.GameState;
import com.domino.game.PlacedTile;
import com.domino.game.PlayerState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record PlayerObservation(
        String myPlayerId,
        List<String> playerIdsInOrder,
        List<DominoTile> myHand,
        int myHandPips,
        List<PlacedTile> chain,
        boolean chainOpen,
        int leftEnd,
        int rightEnd,
        int boneyardCount,
        int[] handSizes,
        boolean[][] opponentKnocks,
        int[] matchScores
) {

    private static final int NUM_SUITS = 7;

    public static PlayerObservation from(
            GameState state,
            String playerId,
            RoundTracker tracker,
            Map<String, Integer> scoresByPlayer
    ) {
        List<PlayerState> allPlayers = state.players();
        int count = allPlayers.size();

        int myIdx = -1;
        for (int i = 0; i < count; i++) {
            if (allPlayers.get(i).id().equals(playerId)) {
                myIdx = i;
                break;
            }
        }
        if (myIdx < 0) {
            throw new IllegalArgumentException("Player not found in state: " + playerId);
        }

        List<String> orderedIds = new ArrayList<>(count);
        int[] handSizes = new int[count];
        int[] matchScores = new int[count];
        boolean[][] knocks = new boolean[Math.max(0, count - 1)][NUM_SUITS];

        for (int offset = 0; offset < count; offset++) {
            PlayerState ps = allPlayers.get((myIdx + offset) % count);
            orderedIds.add(ps.id());
            handSizes[offset] = ps.hand().size();
            matchScores[offset] = scoresByPlayer == null ? 0 : scoresByPlayer.getOrDefault(ps.id(), 0);

            if (offset > 0 && tracker != null) {
                for (int suit = 0; suit < NUM_SUITS; suit++) {
                    knocks[offset - 1][suit] = tracker.hasKnocked(ps.id(), suit);
                }
            }
        }

        PlayerState me = allPlayers.get(myIdx);
        return new PlayerObservation(
                playerId,
                List.copyOf(orderedIds),
                me.hand(),
                me.pips(),
                state.chain(),
                state.chainOpen(),
                state.leftEnd(),
                state.rightEnd(),
                state.boneyardCount(),
                handSizes,
                knocks,
                matchScores
        );
    }
}