package com.domino.game;

/**
 * House rules that authentic Kozel descriptions do not fully agree on,
 * kept in one place so they can be changed without rewriting the engine.
 *
 * <p>Defaults:
 * <ul>
 *   <li>2 and 3 players receive 7 tiles. 4 players receive 5, leaving an 8-tile boneyard.</li>
 *   <li>The highest double in hand opens, otherwise the heaviest tile, and that tile must be played.</li>
 *   <li>Doubles are not spinners. The chain has two ends only.</li>
 *   <li>A player with no move draws one tile at a time until they can play or the boneyard is empty.</li>
 *   <li>A blocked round is won by the lowest remaining pip total. An exact tie scores nothing.</li>
 *   <li>Match points are penalties. Reaching 101 makes that player the goat.</li>
 * </ul>
 */
public record GameRules(
        int handSize2,
        int handSize3,
        int handSize4,
        ScoringMode scoringMode,
        TiePolicy tiePolicy,
        OpeningRule opening,
        boolean mustPlayOpeningTile,
        int goatThreshold,
        boolean endMatchAtGoat
) {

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
}
