package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class RoundView {

    private final String reason;
    private final boolean tie;
    private final List<String> winnerIds;
    private final Map<String, Integer> remainingPips;
    private final Map<String, Integer> pointsAwarded;
    private final String summary;

    @JsonCreator
    public RoundView(
            @JsonProperty("reason") String reason,
            @JsonProperty("tie") boolean tie,
            @JsonProperty("winnerIds") List<String> winnerIds,
            @JsonProperty("remainingPips") Map<String, Integer> remainingPips,
            @JsonProperty("pointsAwarded") Map<String, Integer> pointsAwarded,
            @JsonProperty("summary") String summary
    ) {
        this.reason = reason;
        this.tie = tie;
        this.winnerIds = winnerIds == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(winnerIds));
        this.remainingPips = remainingPips == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(remainingPips));
        this.pointsAwarded = pointsAwarded == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(pointsAwarded));
        this.summary = summary;
    }

    public String getReason() { return reason; }
    public boolean isTie() { return tie; }
    public List<String> getWinnerIds() { return winnerIds; }
    public Map<String, Integer> getRemainingPips() { return remainingPips; }
    public Map<String, Integer> getPointsAwarded() { return pointsAwarded; }
    public String getSummary() { return summary; }

    public String reason() { return reason; }
    public boolean tie() { return tie; }
    public List<String> winnerIds() { return winnerIds; }
    public Map<String, Integer> remainingPips() { return remainingPips; }
    public Map<String, Integer> pointsAwarded() { return pointsAwarded; }
    public String summary() { return summary; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RoundView that)) return false;
        return tie == that.tie
                && Objects.equals(reason, that.reason)
                && Objects.equals(winnerIds, that.winnerIds)
                && Objects.equals(remainingPips, that.remainingPips)
                && Objects.equals(pointsAwarded, that.pointsAwarded)
                && Objects.equals(summary, that.summary);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reason, tie, winnerIds, remainingPips, pointsAwarded, summary);
    }

    @Override
    public String toString() {
        return "RoundView{reason='" + reason + "', tie=" + tie + ", winnerIds=" + winnerIds
                + ", summary='" + summary + "'}";
    }
}
