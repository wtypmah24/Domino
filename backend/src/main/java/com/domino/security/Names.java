package com.domino.security;

import com.domino.game.GameErrorCode;
import com.domino.game.GameException;

import java.util.regex.Pattern;

public final class Names {

    private static final Pattern ALLOWED = Pattern.compile("^[\\p{L}\\p{N}][\\p{L}\\p{N} ._'\\-]{0,19}$");

    private Names() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            throw new GameException(GameErrorCode.INVALID_NAME, "Enter a nickname");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (!ALLOWED.matcher(name).matches()) {
            throw new GameException(GameErrorCode.INVALID_NAME, "Use 1–20 letters or numbers");
        }
        return name;
    }
}
