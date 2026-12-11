package com.domino.game;

/**
 * How a finished round changes match points.
 * Classic Kozel treats points as a penalty: every player who did not win
 * records the pips still in their own hand. The alternative awards the
 * winner the sum of everyone else's remaining pips.
 */
public enum ScoringMode {
    LOSER_RECORDS_OWN_PIPS,
    WINNER_GAINS_OPPONENTS_PIPS
}
