package com.domino.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TileSet {

    public static final int SIZE = 28;

    private static final List<DominoTile> STANDARD = build();

    private TileSet() {
    }

    public static List<DominoTile> standard() {
        return STANDARD;
    }

    public static DominoTile byEnds(int left, int right) {
        int a = Math.min(left, right);
        int b = Math.max(left, right);
        for (DominoTile tile : STANDARD) {
            if (tile.a() == a && tile.b() == b) {
                return tile;
            }
        }
        throw new IllegalArgumentException("No tile " + left + "-" + right);
    }

    private static List<DominoTile> build() {
        List<DominoTile> tiles = new ArrayList<>();
        int id = 0;
        for (int a = 0; a <= 6; a++) {
            for (int b = a; b <= 6; b++) {
                tiles.add(new DominoTile(id++, a, b));
            }
        }
        if (tiles.size() != SIZE) {
            throw new IllegalStateException("Double-six must contain 28 tiles");
        }
        return Collections.unmodifiableList(tiles);
    }
}
