package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class ServerEvent {

    private final String type;
    private final String code;
    private final String message;
    private final String rejoinToken;
    private final String actorPlayerId;
    private final TileView drawnTile;
    private final GameView state;

    @JsonCreator
    public ServerEvent(
            @JsonProperty("type") String type,
            @JsonProperty("code") String code,
            @JsonProperty("message") String message,
            @JsonProperty("rejoinToken") String rejoinToken,
            @JsonProperty("actorPlayerId") String actorPlayerId,
            @JsonProperty("drawnTile") TileView drawnTile,
            @JsonProperty("state") GameView state
    ) {
        this.type = type;
        this.code = code;
        this.message = message;
        this.rejoinToken = rejoinToken;
        this.actorPlayerId = actorPlayerId;
        this.drawnTile = drawnTile;
        this.state = state;
    }

    public static ServerEvent of(String type, GameView state) {
        return new ServerEvent(type, null, null, null, null, null, state);
    }

    public static ServerEvent withRejoinToken(String type, String rejoinToken, String actorPlayerId, GameView state) {
        return new ServerEvent(type, null, null, rejoinToken, actorPlayerId, null, state);
    }

    public static ServerEvent withActor(String type, String actorPlayerId, GameView state) {
        return new ServerEvent(type, null, null, null, actorPlayerId, null, state);
    }

    public static ServerEvent tileDrawn(String actorPlayerId, TileView drawnTile, GameView state) {
        return new ServerEvent("TILE_DRAWN", null, null, null, actorPlayerId, drawnTile, state);
    }

    public static ServerEvent error(String code, String message) {
        return new ServerEvent("ERROR", code, message, null, null, null, null);
    }

    public String getType() { return type; }
    public String getCode() { return code; }
    public String getMessage() { return message; }
    public String getRejoinToken() { return rejoinToken; }
    public String getActorPlayerId() { return actorPlayerId; }
    public TileView getDrawnTile() { return drawnTile; }
    public GameView getState() { return state; }

    public String type() { return type; }
    public String code() { return code; }
    public String message() { return message; }
    public String rejoinToken() { return rejoinToken; }
    public String actorPlayerId() { return actorPlayerId; }
    public TileView drawnTile() { return drawnTile; }
    public GameView state() { return state; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ServerEvent that)) return false;
        return Objects.equals(type, that.type)
                && Objects.equals(code, that.code)
                && Objects.equals(message, that.message)
                && Objects.equals(rejoinToken, that.rejoinToken)
                && Objects.equals(actorPlayerId, that.actorPlayerId)
                && Objects.equals(drawnTile, that.drawnTile)
                && Objects.equals(state, that.state);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, code, message, rejoinToken, actorPlayerId, drawnTile, state);
    }

    @Override
    public String toString() {
        return "ServerEvent{type='" + type + "', code='" + code + "', actorPlayerId='" + actorPlayerId + "'}";
    }
}
