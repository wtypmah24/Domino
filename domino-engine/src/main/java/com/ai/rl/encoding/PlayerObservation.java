package com.ai.rl.encoding;

import com.domino.game.DominoTile;
import com.domino.game.GameState;
import com.domino.game.PlacedTile;
import com.domino.game.PlayerState;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PlayerObservation {

    private static final int NUM_SUITS = 7;

    private final String myPlayerId;
    private final List<String> playerIdsInOrder;
    private final List<DominoTile> myHand;
    private final int myHandPips;
    private final List<PlacedTile> chain;
    private final boolean chainOpen;
    private final int leftEnd;
    private final int rightEnd;
    private final int boneyardCount;
    private final int[] handSizes;
    private final boolean[][] opponentKnocks;
    private final int[] matchScores;

    @JsonCreator
    public PlayerObservation(
            @JsonProperty("myPlayerId") String myPlayerId,
            @JsonProperty("playerIdsInOrder") List<String> playerIdsInOrder,
            @JsonProperty("myHand") List<DominoTile> myHand,
            @JsonProperty("myHandPips") int myHandPips,
            @JsonProperty("chain") List<PlacedTile> chain,
            @JsonProperty("chainOpen") boolean chainOpen,
            @JsonProperty("leftEnd") int leftEnd,
            @JsonProperty("rightEnd") int rightEnd,
            @JsonProperty("boneyardCount") int boneyardCount,
            @JsonProperty("handSizes") int[] handSizes,
            @JsonProperty("opponentKnocks") boolean[][] opponentKnocks,
            @JsonProperty("matchScores") int[] matchScores
    ) {
        this.myPlayerId = myPlayerId;
        this.playerIdsInOrder = immutableList(playerIdsInOrder);
        this.myHand = immutableList(myHand);
        this.myHandPips = myHandPips;
        this.chain = immutableList(chain);
        this.chainOpen = chainOpen;
        this.leftEnd = leftEnd;
        this.rightEnd = rightEnd;
        this.boneyardCount = boneyardCount;
        this.handSizes = handSizes == null ? new int[0] : handSizes;
        this.opponentKnocks = opponentKnocks == null ? new boolean[0][0] : opponentKnocks;
        this.matchScores = matchScores == null ? new int[0] : matchScores;
    }

    private static <T> List<T> immutableList(List<T> source) {
        if (source == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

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
                orderedIds,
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

    public String getMyPlayerId() { return myPlayerId; }
    public List<String> getPlayerIdsInOrder() { return playerIdsInOrder; }
    public List<DominoTile> getMyHand() { return myHand; }
    public int getMyHandPips() { return myHandPips; }
    public List<PlacedTile> getChain() { return chain; }
    public boolean isChainOpen() { return chainOpen; }
    public int getLeftEnd() { return leftEnd; }
    public int getRightEnd() { return rightEnd; }
    public int getBoneyardCount() { return boneyardCount; }
    public int[] getHandSizes() { return handSizes; }
    public boolean[][] getOpponentKnocks() { return opponentKnocks; }
    public int[] getMatchScores() { return matchScores; }

    public String myPlayerId() { return myPlayerId; }
    public List<String> playerIdsInOrder() { return playerIdsInOrder; }
    public List<DominoTile> myHand() { return myHand; }
    public int myHandPips() { return myHandPips; }
    public List<PlacedTile> chain() { return chain; }
    public boolean chainOpen() { return chainOpen; }
    public int leftEnd() { return leftEnd; }
    public int rightEnd() { return rightEnd; }
    public int boneyardCount() { return boneyardCount; }
    public int[] handSizes() { return handSizes; }
    public boolean[][] opponentKnocks() { return opponentKnocks; }
    public int[] matchScores() { return matchScores; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerObservation that)) return false;
        return myHandPips == that.myHandPips
                && chainOpen == that.chainOpen
                && leftEnd == that.leftEnd
                && rightEnd == that.rightEnd
                && boneyardCount == that.boneyardCount
                && Objects.equals(myPlayerId, that.myPlayerId)
                && Objects.equals(playerIdsInOrder, that.playerIdsInOrder)
                && Objects.equals(myHand, that.myHand)
                && Objects.equals(chain, that.chain)
                && Arrays.equals(handSizes, that.handSizes)
                && Arrays.deepEquals(opponentKnocks, that.opponentKnocks)
                && Arrays.equals(matchScores, that.matchScores);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(myPlayerId, playerIdsInOrder, myHand, myHandPips,
                chain, chainOpen, leftEnd, rightEnd, boneyardCount);
        result = 31 * result + Arrays.hashCode(handSizes);
        result = 31 * result + Arrays.deepHashCode(opponentKnocks);
        result = 31 * result + Arrays.hashCode(matchScores);
        return result;
    }

    @Override
    public String toString() {
        return "PlayerObservation{myPlayerId='" + myPlayerId + "', myHandPips=" + myHandPips
                + ", boneyardCount=" + boneyardCount + "}";
    }
}
