package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class TileView {

    private final int id;
    private final int a;
    private final int b;

    @JsonCreator
    public TileView(
            @JsonProperty("id") int id,
            @JsonProperty("a") int a,
            @JsonProperty("b") int b
    ) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TileView that)) return false;
        return id == that.id && a == that.a && b == that.b;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, a, b);
    }

    @Override
    public String toString() {
        return "TileView{id=" + id + ", a=" + a + ", b=" + b + "}";
    }
}
