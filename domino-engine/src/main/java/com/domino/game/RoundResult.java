package com.domino.game;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class RoundResult {

    private final RoundEndReason reason;
    private final List<String> winnerIds;
    private final boolean tie;
    private final Map<String, Integer> remainingPips;
    private final Map<String, Integer> penaltiesAwarded;

    @JsonCreator
    public RoundResult(
            @JsonProperty("reason") RoundEndReason reason,
            @JsonProperty("winnerIds") List<String> winnerIds,
            @JsonProperty("tie") boolean tie,
            @JsonProperty("remainingPips") Map<String, Integer> remainingPips,
            @JsonProperty("penaltiesAwarded") Map<String, Integer> penaltiesAwarded
    ) {
        this.reason = reason;
        this.winnerIds = winnerIds == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(winnerIds));
        this.tie = tie;
        this.remainingPips = remainingPips == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(remainingPips));
        this.penaltiesAwarded = penaltiesAwarded == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(penaltiesAwarded));
    }

    public RoundEndReason getReason() {
        return reason;
    }

    public List<String> getWinnerIds() {
        return winnerIds;
    }

    public boolean isTie() {
        return tie;
    }

    public Map<String, Integer> getRemainingPips() {
        return remainingPips;
    }

    public Map<String, Integer> getPenaltiesAwarded() {
        return penaltiesAwarded;
    }

    public RoundEndReason reason() {
        return reason;
    }

    public List<String> winnerIds() {
        return winnerIds;
    }

    public boolean tie() {
        return tie;
    }

    public Map<String, Integer> remainingPips() {
        return remainingPips;
    }

    public Map<String, Integer> penaltiesAwarded() {
        return penaltiesAwarded;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RoundResult that)) return false;
        return tie == that.tie
                && reason == that.reason
                && Objects.equals(winnerIds, that.winnerIds)
                && Objects.equals(remainingPips, that.remainingPips)
                && Objects.equals(penaltiesAwarded, that.penaltiesAwarded);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reason, winnerIds, tie, remainingPips, penaltiesAwarded);
    }

    @Override
    public String toString() {
        return "RoundResult{reason=" + reason + ", winnerIds=" + winnerIds
                + ", tie=" + tie + ", penaltiesAwarded=" + penaltiesAwarded + "}";
    }
}
