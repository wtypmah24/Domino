package com.domino.game;

public class GameException extends RuntimeException {

    private final GameErrorCode code;

    public GameException(GameErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public GameErrorCode code() {
        return code;
    }
}
