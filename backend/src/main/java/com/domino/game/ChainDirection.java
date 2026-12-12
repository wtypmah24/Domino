package com.domino.game;

public enum ChainDirection {
    ANCHOR,
    UP,
    DOWN,
    LEFT,
    RIGHT;

    public boolean isGrowthDirection() {
        return this != ANCHOR;
    }

    public ChainDirection opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
            case ANCHOR -> ANCHOR;
        };
    }
}
