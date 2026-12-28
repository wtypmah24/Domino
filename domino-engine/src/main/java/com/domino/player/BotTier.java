package com.domino.player;

public enum BotTier {
    ALPHA_PLUS("Alpha-Plus"),
    BETA_PLUS("Beta-Plus"),
    GAMMA("Gamma"),
    DELTA("Delta"),
    EPSILON("Epsilon"),
    EPSILON_MINUS("Epsilon-Minus");

    private final String defaultNickname;

    BotTier(String defaultNickname) {
        this.defaultNickname = defaultNickname;
    }

    public String defaultNickname() {
        return defaultNickname;
    }
}
