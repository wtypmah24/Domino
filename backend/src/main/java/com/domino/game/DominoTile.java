package com.domino.game;

public record DominoTile(int id, int a, int b) {

    public DominoTile {
        if (a < 0 || b < 0 || a > 6 || b > 6) {
            throw new IllegalArgumentException("Pip values must be from 0 to 6");
        }
        if (a > b) {
            throw new IllegalArgumentException("Tiles are stored with the lower end first");
        }
    }

    public int pips() {
        return a + b;
    }

    public boolean isDouble() {
        return a == b;
    }

    public boolean matches(int value) {
        return a == value || b == value;
    }

    public int otherEnd(int matched) {
        if (a == matched && b == matched) {
            return a;
        }
        if (a == matched) {
            return b;
        }
        if (b == matched) {
            return a;
        }
        throw new IllegalArgumentException("Tile does not match " + matched);
    }
}
