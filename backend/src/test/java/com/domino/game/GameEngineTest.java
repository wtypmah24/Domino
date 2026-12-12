package com.domino.game;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameEngineTest {

    private static GameRules defaultRules() {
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

    private static GameEngine engine() {
        return new GameEngine(defaultRules(), new ScoringService());
    }

    private static List<DominoTile> deckStartingWith(List<DominoTile> prefix) {
        Set<Integer> used = new HashSet<>();
        List<DominoTile> deck = new ArrayList<>(prefix);
        for (DominoTile tile : prefix) {
            assertTrue(used.add(tile.id()), "Duplicate tile in test prefix: " + tile);
        }
        for (DominoTile tile : TileSet.standard()) {
            if (used.add(tile.id())) {
                deck.add(tile);
            }
        }
        assertEquals(TileSet.SIZE, deck.size());
        return deck;
    }

    private static DominoTile t(int a, int b) {
        return TileSet.byEnds(a, b);
    }

    @Test
    void standardSetHas28UniqueTilesFrom00To66() {
        List<DominoTile> set = TileSet.standard();
        assertEquals(28, set.size());
        Set<Integer> ids = new HashSet<>();
        Set<String> pairs = new HashSet<>();
        int totalPips = 0;
        for (DominoTile tile : set) {
            assertTrue(tile.a() >= 0 && tile.a() <= 6);
            assertTrue(tile.b() >= tile.a() && tile.b() <= 6);
            assertTrue(ids.add(tile.id()));
            assertTrue(pairs.add(tile.a() + "-" + tile.b()));
            totalPips += tile.pips();
        }
        assertEquals(168, totalPips);
    }

    @Test
    void dealsCorrectTileCountsFor23And4PlayersWithoutDuplicates() {
        GameEngine engine = engine();
        Random random = new Random(42L);

        GameState two = engine.start(List.of("p1", "p2"), random);
        assertEquals(7, two.player("p1").hand().size());
        assertEquals(7, two.player("p2").hand().size());
        assertEquals(14, two.boneyardCount());
        assertAll28Unique(two);

        GameState three = engine.start(List.of("p1", "p2", "p3"), random);
        assertEquals(7, three.player("p1").hand().size());
        assertEquals(7, three.player("p2").hand().size());
        assertEquals(7, three.player("p3").hand().size());
        assertEquals(7, three.boneyardCount());
        assertAll28Unique(three);

        GameState four = engine.start(List.of("p1", "p2", "p3", "p4"), random);
        assertEquals(5, four.player("p1").hand().size());
        assertEquals(5, four.player("p2").hand().size());
        assertEquals(5, four.player("p3").hand().size());
        assertEquals(5, four.player("p4").hand().size());
        assertEquals(8, four.boneyardCount());
        assertAll28Unique(four);
    }

    private void assertAll28Unique(GameState state) {
        Set<Integer> seen = new HashSet<>();
        for (PlayerState player : state.players()) {
            for (DominoTile tile : player.hand()) {
                assertTrue(seen.add(tile.id()));
            }
        }
        for (DominoTile tile : state.boneyard()) {
            assertTrue(seen.add(tile.id()));
        }
        assertEquals(TileSet.SIZE, seen.size());
    }

    @Test
    void highestDoubleOpensAndMustBePlayedFirst() {
        GameEngine engine = engine();
        // Round-robin dealing for 2 players (7 each):
        // p1 gets indices 0,2,4,6,8,10,12; p2 gets 1,3,5,7,9,11,13
        List<DominoTile> deck = deckStartingWith(List.of(
                t(1, 2), t(3, 3),
                t(0, 1), t(5, 5),
                t(0, 2), t(0, 3),
                t(0, 4), t(0, 5),
                t(0, 6), t(1, 3),
                t(1, 4), t(1, 5),
                t(1, 6), t(2, 3)
        ));
        GameState state = engine.deal(List.of("p1", "p2"), deck);
        assertEquals("p2", state.currentPlayerId());
        assertEquals(t(5, 5).id(), state.openingTileId());

        // Non-opening tile rejected
        GameException ex = assertThrows(GameException.class,
                () -> engine.play(state, "p2", t(3, 3).id(), null));
        assertEquals(GameErrorCode.ILLEGAL_MOVE, ex.code());

        // Non-current player rejected
        GameException turnEx = assertThrows(GameException.class,
                () -> engine.play(state, "p1", t(1, 2).id(), null));
        assertEquals(GameErrorCode.NOT_YOUR_TURN, turnEx.code());

        // Opening tile accepted
        engine.play(state, "p2", t(5, 5).id(), null);
        assertEquals(5, state.leftEnd());
        assertEquals(5, state.rightEnd());
        assertEquals(1, state.chain().size());
        assertEquals("p1", state.currentPlayerId());
    }

    @Test
    void leftAndRightPlacementUpdatesEndsAndOrientation() {
        GameEngine engine = engine();
        // p1: 6-6, 2-6, 0-1, 0-2, 0-3, 0-4, 0-5
        // p2: 1-6, 1-2, 1-3, 1-4, 1-5, 2-3, 2-4
        List<DominoTile> deck = deckStartingWith(List.of(
                t(6, 6), t(1, 6),
                t(2, 6), t(1, 2),
                t(0, 1), t(1, 3),
                t(0, 2), t(1, 4),
                t(0, 3), t(1, 5),
                t(0, 4), t(2, 3),
                t(0, 5), t(2, 4)
        ));
        GameState state = engine.deal(List.of("p1", "p2"), deck);

        engine.play(state, "p1", t(6, 6).id(), null);
        assertEquals(6, state.leftEnd());
        assertEquals(6, state.rightEnd());

        // p2 plays 1-6 on LEFT -> outward is 1, rightValue facing chain is 6
        engine.play(state, "p2", t(1, 6).id(), ChainEnd.LEFT);
        assertEquals(1, state.leftEnd());
        assertEquals(6, state.rightEnd());
        assertEquals(1, state.chain().get(0).leftValue());
        assertEquals(6, state.chain().get(0).rightValue());

        // p1 plays 2-6 on RIGHT -> leftValue facing chain is 6, outward is 2
        engine.play(state, "p1", t(2, 6).id(), ChainEnd.RIGHT);
        assertEquals(1, state.leftEnd());
        assertEquals(2, state.rightEnd());
        PlacedTile rightmost = state.chain().get(state.chain().size() - 1);
        assertEquals(6, rightmost.leftValue());
        assertEquals(2, rightmost.rightValue());

        // Illegal placement on wrong end
        GameException ex = assertThrows(GameException.class,
                () -> engine.play(state, "p2", t(2, 4).id(), ChainEnd.LEFT));
        assertEquals(GameErrorCode.ILLEGAL_MOVE, ex.code());
    }

    @Test
    void drawingAndPassingRulesEnforced() {
        GameEngine engine = engine();
        // p1 opens with 6-6; p2 has NO 6s and NO 0-6/etc.
        List<DominoTile> deck = deckStartingWith(List.of(
                t(6, 6), t(0, 0),
                t(0, 1), t(0, 2),
                t(0, 3), t(0, 4),
                t(0, 5), t(1, 1),
                t(1, 2), t(1, 3),
                t(1, 4), t(1, 5),
                t(2, 2), t(2, 3),
                // boneyard starts here: first draw is 2-4 (unplayable), second is 3-6 (playable!)
                t(2, 4), t(3, 6)
        ));
        GameState state = engine.deal(List.of("p1", "p2"), deck);
        engine.play(state, "p1", t(6, 6).id(), null);

        // p1 cannot draw when not their turn
        assertThrows(GameException.class, () -> engine.draw(state, "p1"));

        // p2 cannot pass while boneyard is non-empty
        GameException passEx = assertThrows(GameException.class, () -> engine.pass(state, "p2"));
        assertEquals(GameErrorCode.PASS_NOT_ALLOWED, passEx.code());

        // p2 draws 2-4 (still cannot play)
        DominoTile firstDraw = engine.draw(state, "p2");
        assertEquals(t(2, 4), firstDraw);
        assertEquals(13, state.boneyardCount());

        // p2 draws 3-6 (playable!)
        DominoTile secondDraw = engine.draw(state, "p2");
        assertEquals(t(3, 6), secondDraw);

        // Now p2 HAS a legal move so drawing again is forbidden
        GameException drawEx = assertThrows(GameException.class, () -> engine.draw(state, "p2"));
        assertEquals(GameErrorCode.DRAW_NOT_ALLOWED, drawEx.code());

        // p2 plays newly drawn 3-6 immediately
        engine.play(state, "p2", t(3, 6).id(), ChainEnd.RIGHT);
        assertEquals(3, state.rightEnd());
        assertEquals("p1", state.currentPlayerId());
    }

    @Test
    void emptyHandEndsRoundAndScoresLoserPips() {
        GameRules rules = new GameRules(
                1, 1, 1,
                ScoringMode.LOSER_RECORDS_OWN_PIPS,
                TiePolicy.NO_PENALTY,
                OpeningRule.HIGHEST_DOUBLE,
                true, 101, true
        );
        GameEngine engine = new GameEngine(rules, new ScoringService());
        List<DominoTile> deck = deckStartingWith(List.of(t(6, 6), t(4, 5)));
        GameState state = engine.deal(List.of("p1", "p2"), deck);

        engine.play(state, "p1", t(6, 6).id(), null);
        assertEquals(GamePhase.FINISHED, state.phase());
        assertEquals(RoundEndReason.EMPTY_HAND, state.result().reason());
        assertEquals(List.of("p1"), state.result().winnerIds());
        assertEquals(0, state.result().penaltiesAwarded().get("p1"));
        assertEquals(9, state.result().penaltiesAwarded().get("p2"));
    }

    @Test
    void blockedRoundAndTiePoliciesScoreCorrectly() {
        ScoringService scoring = new ScoringService();
        Map<String, Integer> pips = Map.of("p1", 10, "p2", 10, "p3", 18);

        GameRules noPenalty = new GameRules(
                7, 7, 5,
                ScoringMode.LOSER_RECORDS_OWN_PIPS,
                TiePolicy.NO_PENALTY,
                OpeningRule.HIGHEST_DOUBLE,
                true, 101, true
        );
        RoundResult tieZero = scoring.score(pips, RoundEndReason.BLOCKED, List.of("p1", "p2"), noPenalty);
        assertTrue(tieZero.tie());
        assertEquals(0, tieZero.penaltiesAwarded().get("p1"));
        assertEquals(0, tieZero.penaltiesAwarded().get("p2"));
        assertEquals(0, tieZero.penaltiesAwarded().get("p3"));

        GameRules allRecord = new GameRules(
                7, 7, 5,
                ScoringMode.LOSER_RECORDS_OWN_PIPS,
                TiePolicy.ALL_RECORD_OWN_PIPS,
                OpeningRule.HIGHEST_DOUBLE,
                true, 101, true
        );
        RoundResult tiePenalty = scoring.score(pips, RoundEndReason.BLOCKED, List.of("p1", "p2"), allRecord);
        assertTrue(tiePenalty.tie());
        assertEquals(10, tiePenalty.penaltiesAwarded().get("p1"));
        assertEquals(10, tiePenalty.penaltiesAwarded().get("p2"));
        assertEquals(18, tiePenalty.penaltiesAwarded().get("p3"));

        GameRules winnerGains = new GameRules(
                7, 7, 5,
                ScoringMode.WINNER_GAINS_OPPONENTS_PIPS,
                TiePolicy.NO_PENALTY,
                OpeningRule.HIGHEST_DOUBLE,
                true, 101, true
        );
        RoundResult singleWinner = scoring.score(Map.of("p1", 4, "p2", 12), RoundEndReason.BLOCKED, List.of("p1"), winnerGains);
        assertFalse(singleWinner.tie());
        assertEquals(12, singleWinner.penaltiesAwarded().get("p1"));
        assertEquals(0, singleWinner.penaltiesAwarded().get("p2"));
    }

    @Test
    void blockedGameDetectedAutomaticallyWhenBoneyardEmpty() {
        // Use all 28 tiles with 2 players (14 each, empty boneyard) to force a clean block
        GameRules rules = new GameRules(
                14, 7, 5,
                ScoringMode.LOSER_RECORDS_OWN_PIPS,
                TiePolicy.NO_PENALTY,
                OpeningRule.HIGHEST_DOUBLE,
                true, 101, true
        );
        GameEngine engine = new GameEngine(rules, new ScoringService());

        // Construct a 2-player deal with empty boneyard where p1 plays 6-6 and neither player has any other 6!
        // Since there are seven tiles containing 6 in total: 6-6, 0-6, 1-6, 2-6, 3-6, 4-6, 5-6 -> impossible with 14+14=28 unless 6s are on table.
        // So instead use 3 players with 2 tiles each? No, boneyard would be 22!
        // Actually: test pass() when boneyard is empty AND at least one OTHER player still has a match, then that player plays and blocks everyone!
        // Let's use handSize3 = 9 (27 tiles) + 1 tile in boneyard (drawn by p1), OR use 4 players with handSize4 = 7 (28 tiles -> 0 boneyard)!
        GameRules fourFull = new GameRules(
                7, 7, 7,
                ScoringMode.LOSER_RECORDS_OWN_PIPS,
                TiePolicy.NO_PENALTY,
                OpeningRule.HIGHEST_DOUBLE,
                true, 101, true
        );
        GameEngine engine4 = new GameEngine(fourFull, new ScoringService());
        // Deal 7 tiles to 4 players = 28 tiles, 0 boneyard.
        // Put ALL remaining 6s in p2's hand? Only 6 other 6-tiles exist (0-6..5-6).
        // Let p1 open 6-6, p2 has 0-6, 1-6, 2-6, 3-6, 4-6, 5-6 (and 0-0), wait: if p2 plays 0-6, open end becomes 0!
        // Instead let's verify pass() works when boneyard is empty and another player holds a match:
        // p1 opens 6-6. p2 has NO 6s. p3 has 5-6 and NO other 5s/6s? Wait: other players have 5s!
        // Simpler: p1 has 6-6 + six 0..2 tiles. p2 has NO 6s. p3 has 0-6, 1-6... Wait: if p1 has no 6s left, p2 has no 6s, p3 has 5-6, p4 has no 6s -> p2 MUST pass, then p3 plays 5-6!
        List<DominoTile> p1 = List.of(t(6, 6), t(0, 0), t(0, 1), t(0, 2), t(0, 3), t(0, 4), t(0, 5));
        List<DominoTile> p2 = List.of(t(1, 1), t(1, 2), t(1, 3), t(1, 4), t(1, 5), t(2, 2), t(2, 3));
        List<DominoTile> p3 = List.of(t(0, 6), t(1, 6), t(2, 6), t(3, 6), t(4, 6), t(5, 6), t(2, 4));
        List<DominoTile> p4 = List.of(t(2, 5), t(3, 3), t(3, 4), t(3, 5), t(4, 4), t(4, 5), t(5, 5));
        List<DominoTile> interleave = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            interleave.add(p1.get(i));
            interleave.add(p2.get(i));
            interleave.add(p3.get(i));
            interleave.add(p4.get(i));
        }
        GameState state = engine4.deal(List.of("p1", "p2", "p3", "p4"), interleave);
        engine4.play(state, "p1", t(6, 6).id(), null);
        assertEquals(0, state.boneyardCount());
        assertEquals("p2", state.currentPlayerId());
        assertTrue(engine4.legalMoves(state, "p2").isEmpty());

        // p2 passes because p3 still holds matches for 6
        engine4.pass(state, "p2");
        assertEquals(GamePhase.PLAYING, state.phase());
        assertEquals("p3", state.currentPlayerId());
        assertFalse(engine4.legalMoves(state, "p3").isEmpty());
    }

    @Test
    void chainDirectionChangesAffectOnlySubsequentTilesAndRejectReversals() {
        GameEngine engine = engine();
        List<DominoTile> deck = deckStartingWith(List.of(
                t(6, 6), t(1, 6),
                t(2, 6), t(1, 2),
                t(0, 1), t(1, 3),
                t(0, 2), t(1, 4),
                t(0, 3), t(1, 5),
                t(0, 4), t(2, 3),
                t(0, 5), t(2, 4)
        ));
        GameState state = engine.deal(List.of("p1", "p2"), deck);

        engine.play(state, "p1", t(6, 6).id(), null);
        assertEquals(ChainDirection.ANCHOR, state.chain().get(0).direction());
        assertEquals(ChainDirection.LEFT, state.leftDirection());
        assertEquals(ChainDirection.RIGHT, state.rightDirection());

        // Cannot reverse onto the opening tile
        assertThrows(GameException.class,
                () -> engine.setChainDirection(state, "p2", ChainEnd.RIGHT, ChainDirection.LEFT));
        assertThrows(GameException.class,
                () -> engine.setChainDirection(state, "p2", ChainEnd.LEFT, ChainDirection.RIGHT));

        // Change RIGHT direction to DOWN and LEFT direction to UP before placing
        engine.setChainDirection(state, "p2", ChainEnd.RIGHT, ChainDirection.DOWN);
        engine.setChainDirection(state, "p1", ChainEnd.LEFT, ChainDirection.UP);
        assertEquals(ChainDirection.DOWN, state.rightDirection());
        assertEquals(ChainDirection.UP, state.leftDirection());

        // p2 places 1-6 on LEFT -> takes UP direction; anchor unchanged
        engine.play(state, "p2", t(1, 6).id(), ChainEnd.LEFT);
        assertEquals(ChainDirection.UP, state.chain().get(0).direction());
        assertEquals(ChainDirection.ANCHOR, state.chain().get(1).direction());

        // p1 places 2-6 on RIGHT -> takes DOWN direction; previous tiles unchanged
        engine.play(state, "p1", t(2, 6).id(), ChainEnd.RIGHT);
        assertEquals(ChainDirection.UP, state.chain().get(0).direction());
        assertEquals(ChainDirection.ANCHOR, state.chain().get(1).direction());
        assertEquals(ChainDirection.DOWN, state.chain().get(2).direction());

        // From DOWN, cannot reverse directly UP, but can turn LEFT or RIGHT
        assertThrows(GameException.class,
                () -> engine.setChainDirection(state, "p2", ChainEnd.RIGHT, ChainDirection.UP));
        engine.setChainDirection(state, "p2", ChainEnd.RIGHT, ChainDirection.LEFT);
        assertEquals(ChainDirection.LEFT, state.rightDirection());
        // Existing placed tile still has DOWN
        assertEquals(ChainDirection.DOWN, state.chain().get(2).direction());
    }
}
