package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ServerEvent(
        String type,
        String code,
        String message,
        String rejoinToken,
        String actorPlayerId,
        TileView drawnTile,
        GameView state
) {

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
}
