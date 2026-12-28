package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class GameView {

    private final String phase;
    private final String roomCode;
    private final String yourPlayerId;
    private final boolean youAreHost;
    private final int maxPlayers;
    private final int minPlayers;
    private final int boneyardCount;
    private final Integer leftEnd;
    private final Integer rightEnd;
    private final String leftDirection;
    private final String rightDirection;
    private final boolean leftAutoVertical;
    private final boolean rightAutoVertical;
    private final String currentPlayerId;
    private final boolean yourTurn;
    private final boolean turnPaused;
    private final String status;
    private final String scoringMode;
    private final int goatThreshold;
    private final boolean lowerScoreIsBetter;
    private final boolean matchOver;
    private final List<String> goatPlayerIds;
    private final List<PlayerView> players;
    private final List<TileView> yourHand;
    private final List<PlacedTileView> chain;
    private final ActionView actions;
    private final RoundView round;
    private final List<RevealedHandView> revealedHands;

    @JsonCreator
    public GameView(
            @JsonProperty("phase") String phase,
            @JsonProperty("roomCode") String roomCode,
            @JsonProperty("yourPlayerId") String yourPlayerId,
            @JsonProperty("youAreHost") boolean youAreHost,
            @JsonProperty("maxPlayers") int maxPlayers,
            @JsonProperty("minPlayers") int minPlayers,
            @JsonProperty("boneyardCount") int boneyardCount,
            @JsonProperty("leftEnd") Integer leftEnd,
            @JsonProperty("rightEnd") Integer rightEnd,
            @JsonProperty("leftDirection") String leftDirection,
            @JsonProperty("rightDirection") String rightDirection,
            @JsonProperty("leftAutoVertical") boolean leftAutoVertical,
            @JsonProperty("rightAutoVertical") boolean rightAutoVertical,
            @JsonProperty("currentPlayerId") String currentPlayerId,
            @JsonProperty("yourTurn") boolean yourTurn,
            @JsonProperty("turnPaused") boolean turnPaused,
            @JsonProperty("status") String status,
            @JsonProperty("scoringMode") String scoringMode,
            @JsonProperty("goatThreshold") int goatThreshold,
            @JsonProperty("lowerScoreIsBetter") boolean lowerScoreIsBetter,
            @JsonProperty("matchOver") boolean matchOver,
            @JsonProperty("goatPlayerIds") List<String> goatPlayerIds,
            @JsonProperty("players") List<PlayerView> players,
            @JsonProperty("yourHand") List<TileView> yourHand,
            @JsonProperty("chain") List<PlacedTileView> chain,
            @JsonProperty("actions") ActionView actions,
            @JsonProperty("round") RoundView round,
            @JsonProperty("revealedHands") List<RevealedHandView> revealedHands
    ) {
        this.phase = phase;
        this.roomCode = roomCode;
        this.yourPlayerId = yourPlayerId;
        this.youAreHost = youAreHost;
        this.maxPlayers = maxPlayers;
        this.minPlayers = minPlayers;
        this.boneyardCount = boneyardCount;
        this.leftEnd = leftEnd;
        this.rightEnd = rightEnd;
        this.leftDirection = leftDirection;
        this.rightDirection = rightDirection;
        this.leftAutoVertical = leftAutoVertical;
        this.rightAutoVertical = rightAutoVertical;
        this.currentPlayerId = currentPlayerId;
        this.yourTurn = yourTurn;
        this.turnPaused = turnPaused;
        this.status = status;
        this.scoringMode = scoringMode;
        this.goatThreshold = goatThreshold;
        this.lowerScoreIsBetter = lowerScoreIsBetter;
        this.matchOver = matchOver;
        this.goatPlayerIds = immutableList(goatPlayerIds);
        this.players = immutableList(players);
        this.yourHand = immutableList(yourHand);
        this.chain = immutableList(chain);
        this.actions = actions;
        this.round = round;
        this.revealedHands = revealedHands == null ? null : immutableList(revealedHands);
    }

    private static <T> List<T> immutableList(List<T> source) {
        if (source == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public String getPhase() { return phase; }
    public String getRoomCode() { return roomCode; }
    public String getYourPlayerId() { return yourPlayerId; }
    public boolean isYouAreHost() { return youAreHost; }
    public int getMaxPlayers() { return maxPlayers; }
    public int getMinPlayers() { return minPlayers; }
    public int getBoneyardCount() { return boneyardCount; }
    public Integer getLeftEnd() { return leftEnd; }
    public Integer getRightEnd() { return rightEnd; }
    public String getLeftDirection() { return leftDirection; }
    public String getRightDirection() { return rightDirection; }
    public boolean isLeftAutoVertical() { return leftAutoVertical; }
    public boolean isRightAutoVertical() { return rightAutoVertical; }
    public String getCurrentPlayerId() { return currentPlayerId; }
    public boolean isYourTurn() { return yourTurn; }
    public boolean isTurnPaused() { return turnPaused; }
    public String getStatus() { return status; }
    public String getScoringMode() { return scoringMode; }
    public int getGoatThreshold() { return goatThreshold; }
    public boolean isLowerScoreIsBetter() { return lowerScoreIsBetter; }
    public boolean isMatchOver() { return matchOver; }
    public List<String> getGoatPlayerIds() { return goatPlayerIds; }
    public List<PlayerView> getPlayers() { return players; }
    public List<TileView> getYourHand() { return yourHand; }
    public List<PlacedTileView> getChain() { return chain; }
    public ActionView getActions() { return actions; }
    public RoundView getRound() { return round; }
    public List<RevealedHandView> getRevealedHands() { return revealedHands; }

    public String phase() { return phase; }
    public String roomCode() { return roomCode; }
    public String yourPlayerId() { return yourPlayerId; }
    public boolean youAreHost() { return youAreHost; }
    public int maxPlayers() { return maxPlayers; }
    public int minPlayers() { return minPlayers; }
    public int boneyardCount() { return boneyardCount; }
    public Integer leftEnd() { return leftEnd; }
    public Integer rightEnd() { return rightEnd; }
    public String leftDirection() { return leftDirection; }
    public String rightDirection() { return rightDirection; }
    public boolean leftAutoVertical() { return leftAutoVertical; }
    public boolean rightAutoVertical() { return rightAutoVertical; }
    public String currentPlayerId() { return currentPlayerId; }
    public boolean yourTurn() { return yourTurn; }
    public boolean turnPaused() { return turnPaused; }
    public String status() { return status; }
    public String scoringMode() { return scoringMode; }
    public int goatThreshold() { return goatThreshold; }
    public boolean lowerScoreIsBetter() { return lowerScoreIsBetter; }
    public boolean matchOver() { return matchOver; }
    public List<String> goatPlayerIds() { return goatPlayerIds; }
    public List<PlayerView> players() { return players; }
    public List<TileView> yourHand() { return yourHand; }
    public List<PlacedTileView> chain() { return chain; }
    public ActionView actions() { return actions; }
    public RoundView round() { return round; }
    public List<RevealedHandView> revealedHands() { return revealedHands; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GameView that)) return false;
        return youAreHost == that.youAreHost
                && maxPlayers == that.maxPlayers
                && minPlayers == that.minPlayers
                && boneyardCount == that.boneyardCount
                && leftAutoVertical == that.leftAutoVertical
                && rightAutoVertical == that.rightAutoVertical
                && yourTurn == that.yourTurn
                && turnPaused == that.turnPaused
                && goatThreshold == that.goatThreshold
                && lowerScoreIsBetter == that.lowerScoreIsBetter
                && matchOver == that.matchOver
                && Objects.equals(phase, that.phase)
                && Objects.equals(roomCode, that.roomCode)
                && Objects.equals(yourPlayerId, that.yourPlayerId)
                && Objects.equals(leftEnd, that.leftEnd)
                && Objects.equals(rightEnd, that.rightEnd)
                && Objects.equals(leftDirection, that.leftDirection)
                && Objects.equals(rightDirection, that.rightDirection)
                && Objects.equals(currentPlayerId, that.currentPlayerId)
                && Objects.equals(status, that.status)
                && Objects.equals(scoringMode, that.scoringMode)
                && Objects.equals(goatPlayerIds, that.goatPlayerIds)
                && Objects.equals(players, that.players)
                && Objects.equals(yourHand, that.yourHand)
                && Objects.equals(chain, that.chain)
                && Objects.equals(actions, that.actions)
                && Objects.equals(round, that.round)
                && Objects.equals(revealedHands, that.revealedHands);
    }

    @Override
    public int hashCode() {
        return Objects.hash(phase, roomCode, yourPlayerId, youAreHost, maxPlayers, minPlayers,
                boneyardCount, leftEnd, rightEnd, leftDirection, rightDirection,
                leftAutoVertical, rightAutoVertical, currentPlayerId, yourTurn, turnPaused,
                status, scoringMode, goatThreshold, lowerScoreIsBetter, matchOver,
                goatPlayerIds, players, yourHand, chain, actions, round, revealedHands);
    }

    @Override
    public String toString() {
        return "GameView{phase='" + phase + "', roomCode='" + roomCode + "', boneyardCount=" + boneyardCount + "}";
    }
}
