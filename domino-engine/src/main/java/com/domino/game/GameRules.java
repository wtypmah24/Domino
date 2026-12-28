package com.domino.game;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * House rules that authentic Kozel descriptions do not fully agree on,
 * kept in one place so they can be changed without rewriting the engine.
 */
public final class GameRules {

    private final int handSize2;
    private final int handSize3;
    private final int handSize4;
    private final ScoringMode scoringMode;
    private final TiePolicy tiePolicy;
    private final OpeningRule opening;
    private final boolean mustPlayOpeningTile;
    private final int goatThreshold;
    private final boolean endMatchAtGoat;

    @JsonCreator
    public GameRules(
            @JsonProperty("handSize2") int handSize2,
            @JsonProperty("handSize3") int handSize3,
            @JsonProperty("handSize4") int handSize4,
            @JsonProperty("scoringMode") ScoringMode scoringMode,
            @JsonProperty("tiePolicy") TiePolicy tiePolicy,
            @JsonProperty("opening") OpeningRule opening,
            @JsonProperty("mustPlayOpeningTile") boolean mustPlayOpeningTile,
            @JsonProperty("goatThreshold") int goatThreshold,
            @JsonProperty("endMatchAtGoat") boolean endMatchAtGoat
    ) {
        this.handSize2 = handSize2;
        this.handSize3 = handSize3;
        this.handSize4 = handSize4;
        this.scoringMode = scoringMode;
        this.tiePolicy = tiePolicy;
        this.opening = opening;
        this.mustPlayOpeningTile = mustPlayOpeningTile;
        this.goatThreshold = goatThreshold;
        this.endMatchAtGoat = endMatchAtGoat;
    }

    public static GameRules defaultKozel() {
        return new GameRules(
                7,
                7,
                5,
                ScoringMode.LOSER_RECORDS_OWN_PIPS,
                TiePolicy.NO_PENALTY,
                OpeningRule.HIGHEST_DOUBLE,
                true,
                101,
                true
        );
    }

    public int getHandSize2() { return handSize2; }
    public int getHandSize3() { return handSize3; }
    public int getHandSize4() { return handSize4; }
    public ScoringMode getScoringMode() { return scoringMode; }
    public TiePolicy getTiePolicy() { return tiePolicy; }
    public OpeningRule getOpening() { return opening; }
    public boolean isMustPlayOpeningTile() { return mustPlayOpeningTile; }
    public int getGoatThreshold() { return goatThreshold; }
    public boolean isEndMatchAtGoat() { return endMatchAtGoat; }

    public int handSize2() { return handSize2; }
    public int handSize3() { return handSize3; }
    public int handSize4() { return handSize4; }
    public ScoringMode scoringMode() { return scoringMode; }
    public TiePolicy tiePolicy() { return tiePolicy; }
    public OpeningRule opening() { return opening; }
    public boolean mustPlayOpeningTile() { return mustPlayOpeningTile; }
    public int goatThreshold() { return goatThreshold; }
    public boolean endMatchAtGoat() { return endMatchAtGoat; }

    public int handSize(int playerCount) {
        int size = switch (playerCount) {
            case 2 -> handSize2;
            case 3 -> handSize3;
            case 4 -> handSize4;
            default -> throw new GameException(GameErrorCode.INVALID_MESSAGE, "Kozel supports 2, 3, or 4 players");
        };
        if (size < 1 || (long) size * playerCount > TileSet.SIZE) {
            throw new GameException(GameErrorCode.INVALID_RULES,
                    "Hand size for " + playerCount + " players does not fit a double-six set");
        }
        return size;
    }

    public void validateConfiguredHands() {
        handSize(2);
        handSize(3);
        handSize(4);
    }

    public boolean lowerScoreIsBetter() {
        return scoringMode == ScoringMode.LOSER_RECORDS_OWN_PIPS;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GameRules that)) return false;
        return handSize2 == that.handSize2
                && handSize3 == that.handSize3
                && handSize4 == that.handSize4
                && mustPlayOpeningTile == that.mustPlayOpeningTile
                && goatThreshold == that.goatThreshold
                && endMatchAtGoat == that.endMatchAtGoat
                && scoringMode == that.scoringMode
                && tiePolicy == that.tiePolicy
                && opening == that.opening;
    }

    @Override
    public int hashCode() {
        return Objects.hash(handSize2, handSize3, handSize4, scoringMode, tiePolicy,
                opening, mustPlayOpeningTile, goatThreshold, endMatchAtGoat);
    }

    @Override
    public String toString() {
        return "GameRules{handSizes=[" + handSize2 + "," + handSize3 + "," + handSize4
                + "], scoringMode=" + scoringMode + ", goatThreshold=" + goatThreshold + "}";
    }
}
