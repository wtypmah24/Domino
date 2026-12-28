package com.ai.rl.encoding;

import com.domino.game.ChainEnd;
import com.domino.game.DominoTile;
import com.domino.game.LegalMove;
import com.domino.game.PlacedTile;
import com.domino.game.TileSet;

import java.util.Arrays;
import java.util.List;

public final class StateEncoder {

    private static final int NUM_TILES = TileSet.SIZE; // 28
    private static final int NUM_SUITS = 7;

    private final int playerCount;
    private final int inputSize;

    public StateEncoder(int playerCount) {
        if (playerCount < 2 || playerCount > 4) {
            throw new IllegalArgumentException("playerCount must be in 2..4");
        }
        this.playerCount = playerCount;
        this.inputSize = NUM_TILES                      // My remaining hand (28)
                + NUM_TILES                             // Dice that have landed on the table (28)
                + NUM_SUITS                             // Open ends of the table (7)
                + (playerCount - 1) * NUM_SUITS         // Matrix of other players' knocks ((P-1)*7)
                + NUM_SUITS                             // The remaining unknown suits / 7f (7)
                + (playerCount + 1)                     // Player hand sizes + the pot / 7f (P+1)
                + 1                                     // The point total of my hand / 60f (1)
                + playerCount;                          // Players' current score / 101f (P)
    }

    public int inputSize() {
        return inputSize;
    }

    public float[] encode(PlayerObservation obs, LegalMove move) {
        float[] features = new float[inputSize];
        DominoTile playedTile = findPlayedTile(obs.myHand(), move.tileId());

        int offset = 0;

        // 1. My remaining hand (28 float, one-hot)
        for (DominoTile tile : obs.myHand()) {
            if (tile.id() != playedTile.id()) {
                features[offset + tile.id()] = 1.0f;
            }
        }
        offset += NUM_TILES;

        // 2. Tiles placed on the table (28 in play, including the selected tile)
        for (PlacedTile placed : obs.chain()) {
            features[offset + placed.tileId()] = 1.0f;
        }
        features[offset + playedTile.id()] = 1.0f;
        offset += NUM_TILES;

        // 3. Open-ended straight draws on the turn (7 float: 0.0 / 0.5 / 1.0)
        int afterLeft;
        int afterRight;
        if (!obs.chainOpen()) {
            afterLeft = playedTile.a();
            afterRight = playedTile.b();
        } else if (move.end() == ChainEnd.LEFT) {
            afterLeft = playedTile.otherEnd(obs.leftEnd());
            afterRight = obs.rightEnd();
        } else {
            afterLeft = obs.leftEnd();
            afterRight = playedTile.otherEnd(obs.rightEnd());
        }
        features[offset + afterLeft] += 0.5f;
        features[offset + afterRight] += 0.5f;
        offset += NUM_SUITS;

        // 4. Matrix of knocks from other players ((playerCount - 1) * 7)
        boolean[][] knocks = obs.opponentKnocks();
        int oppCount = Math.min(knocks.length, playerCount - 1);
        for (int opp = 0; opp < oppCount; opp++) {
            for (int suit = 0; suit < NUM_SUITS; suit++) {
                if (knocks[opp][suit]) {
                    features[offset + opp * NUM_SUITS + suit] = 1.0f;
                }
            }
        }
        offset += (playerCount - 1) * NUM_SUITS;

        // 5. Remaining unknown suits / 7f (7 float)
        int[] unknownSuitCounts = new int[NUM_SUITS];
        Arrays.fill(unknownSuitCounts, 7);

        for (DominoTile tile : obs.myHand()) {
            decrementSuit(unknownSuitCounts, tile.a(), tile.b());
        }
        for (PlacedTile placed : obs.chain()) {
            DominoTile tile = TileSet.standard().get(placed.tileId());
            decrementSuit(unknownSuitCounts, tile.a(), tile.b());
        }
        for (int suit = 0; suit < NUM_SUITS; suit++) {
            features[offset + suit] = unknownSuitCounts[suit] / 7.0f;
        }
        offset += NUM_SUITS;

        // 6. Player hand sizes / 7f and the bazaar / 7f
        int[] handSizes = obs.handSizes();
        int activePlayers = Math.min(handSizes.length, playerCount);
        features[offset] = Math.max(0, handSizes[0] - 1) / 7.0f;
        for (int i = 1; i < activePlayers; i++) {
            features[offset + i] = handSizes[i] / 7.0f;
        }
        features[offset + playerCount] = obs.boneyardCount() / 7.0f;
        offset += playerCount + 1;

        // 7. Total points of my hand after the move / 60f (1 float)
        int afterPips = obs.myHandPips() - playedTile.pips();
        features[offset] = afterPips / 60.0f;
        offset += 1;

        // 8. Current player score / 101f (playerCount float)
        int[] scores = obs.matchScores();
        for (int i = 0; i < Math.min(scores.length, playerCount); i++) {
            features[offset + i] = scores[i] / 101.0f;
        }

        return features;
    }

    private static void decrementSuit(int[] counts, int a, int b) {
        counts[a]--;
        if (a != b) {
            counts[b]--;
        }
    }

    private static DominoTile findPlayedTile(List<DominoTile> hand, int tileId) {
        for (DominoTile tile : hand) {
            if (tile.id() == tileId) {
                return tile;
            }
        }
        throw new IllegalArgumentException("Tile not in hand: " + tileId);
    }
}