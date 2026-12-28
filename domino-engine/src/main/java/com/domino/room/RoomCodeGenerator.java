package com.domino.room;

import java.security.SecureRandom;

public final class RoomCodeGenerator implements RoomCodes {

    static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private final SecureRandom random = new SecureRandom();
    private final int length;

    public RoomCodeGenerator() {
        this(6);
    }

    public RoomCodeGenerator(int length) {
        this.length = length;
    }

    @Override
    public String next() {
        char[] code = new char[length];
        for (int i = 0; i < length; i++) {
            code[i] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new String(code);
    }
}
