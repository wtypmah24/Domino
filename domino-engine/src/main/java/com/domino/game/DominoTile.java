package com.domino.game;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public final class DominoTile {

    private final int id;
    private final int a;
    private final int b;

    @JsonCreator
    public DominoTile(
            @JsonProperty("id") int id,
            @JsonProperty("a") int a,
            @JsonProperty("b") int b
    ) {
        if (a < 0 || b < 0 || a > 6 || b > 6) {
            throw new IllegalArgumentException("Pip values must be from 0 to 6");
        }
        if (a > b) {
            throw new IllegalArgumentException("Tiles are stored with the lower end first");
        }
        this.id = id;
        this.a = a;
        this.b = b;
    }

    public int getId() {
        return id;
    }

    public int getA() {
        return a;
    }

    public int getB() {
        return b;
    }

    public int id() {
        return id;
    }

    public int a() {
        return a;
    }

    public int b() {
        return b;
    }

    public int pips() {
        return a + b;
    }

    @JsonIgnore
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DominoTile that)) return false;
        return id == that.id && a == that.a && b == that.b;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, a, b);
    }

    @Override
    public String toString() {
        return "DominoTile{id=" + id + ", a=" + a + ", b=" + b + "}";
    }
}
