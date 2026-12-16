package com.domino.config;

import com.domino.game.GameRules;
import com.domino.game.OpeningRule;
import com.domino.game.ScoringMode;
import com.domino.game.TiePolicy;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "domino")
public class DominoProperties {

    private String allowedOrigins = "*";
    private int awayGraceSeconds = 300;
    private int roomTtlMinutes = 180;
    private int maxRooms = 1000;
    private long botTurnDelayMillis = 600;
    private String modelsDir;
    private final RateLimit rateLimit = new RateLimit();
    private final Rules rules = new Rules();

    public String getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(String allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    public int getAwayGraceSeconds() {
        return awayGraceSeconds;
    }

    public void setAwayGraceSeconds(int awayGraceSeconds) {
        this.awayGraceSeconds = awayGraceSeconds;
    }

    public int getRoomTtlMinutes() {
        return roomTtlMinutes;
    }

    public void setRoomTtlMinutes(int roomTtlMinutes) {
        this.roomTtlMinutes = roomTtlMinutes;
    }

    public int getMaxRooms() {
        return maxRooms;
    }

    public void setMaxRooms(int maxRooms) {
        this.maxRooms = maxRooms;
    }

    public long getBotTurnDelayMillis() {
        return botTurnDelayMillis;
    }

    public void setBotTurnDelayMillis(long botTurnDelayMillis) {
        this.botTurnDelayMillis = botTurnDelayMillis;
    }

    public String getModelsDir() {
        return modelsDir;
    }

    public void setModelsDir(String modelsDir) {
        this.modelsDir = modelsDir;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public Rules getRules() {
        return rules;
    }

    public GameRules toRules() {
        Rules source = rules;
        return new GameRules(
                source.handSize2,
                source.handSize3,
                source.handSize4,
                source.scoringMode,
                source.tiePolicy,
                source.opening,
                source.mustPlayOpeningTile,
                source.goatThreshold,
                source.endMatchAtGoat);
    }

    public static class RateLimit {
        private int maxMessages = 30;
        private long windowMillis = 5000;

        public int getMaxMessages() {
            return maxMessages;
        }

        public void setMaxMessages(int maxMessages) {
            this.maxMessages = maxMessages;
        }

        public long getWindowMillis() {
            return windowMillis;
        }

        public void setWindowMillis(long windowMillis) {
            this.windowMillis = windowMillis;
        }
    }

    public static class Rules {
        private int handSize2 = 7;
        private int handSize3 = 7;
        private int handSize4 = 5;
        private ScoringMode scoringMode = ScoringMode.LOSER_RECORDS_OWN_PIPS;
        private TiePolicy tiePolicy = TiePolicy.NO_PENALTY;
        private OpeningRule opening = OpeningRule.HIGHEST_DOUBLE;
        private boolean mustPlayOpeningTile = true;
        private int goatThreshold = 101;
        private boolean endMatchAtGoat = true;

        public int getHandSize2() {
            return handSize2;
        }

        public void setHandSize2(int handSize2) {
            this.handSize2 = handSize2;
        }

        public int getHandSize3() {
            return handSize3;
        }

        public void setHandSize3(int handSize3) {
            this.handSize3 = handSize3;
        }

        public int getHandSize4() {
            return handSize4;
        }

        public void setHandSize4(int handSize4) {
            this.handSize4 = handSize4;
        }

        public ScoringMode getScoringMode() {
            return scoringMode;
        }

        public void setScoringMode(ScoringMode scoringMode) {
            this.scoringMode = scoringMode;
        }

        public TiePolicy getTiePolicy() {
            return tiePolicy;
        }

        public void setTiePolicy(TiePolicy tiePolicy) {
            this.tiePolicy = tiePolicy;
        }

        public OpeningRule getOpening() {
            return opening;
        }

        public void setOpening(OpeningRule opening) {
            this.opening = opening;
        }

        public boolean isMustPlayOpeningTile() {
            return mustPlayOpeningTile;
        }

        public void setMustPlayOpeningTile(boolean mustPlayOpeningTile) {
            this.mustPlayOpeningTile = mustPlayOpeningTile;
        }

        public int getGoatThreshold() {
            return goatThreshold;
        }

        public void setGoatThreshold(int goatThreshold) {
            this.goatThreshold = goatThreshold;
        }

        public boolean isEndMatchAtGoat() {
            return endMatchAtGoat;
        }

        public void setEndMatchAtGoat(boolean endMatchAtGoat) {
            this.endMatchAtGoat = endMatchAtGoat;
        }
    }
}