package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClientMessage(
        String type,
        String nickname,
        String roomCode,
        Integer maxPlayers,
        String rejoinToken,
        Integer tileId,
        String end,
        String direction,
        Boolean autoVertical,
        String botTier,
        String playerId
) {

    public ClientMessage(
            String type,
            String nickname,
            String roomCode,
            Integer maxPlayers,
            String rejoinToken,
            Integer tileId,
            String end
    ) {
        this(type, nickname, roomCode, maxPlayers, rejoinToken, tileId, end, null, null, null, null);
    }

    public ClientMessage(
            String type,
            String nickname,
            String roomCode,
            Integer maxPlayers,
            String rejoinToken,
            Integer tileId,
            String end,
            String direction,
            Boolean autoVertical
    ) {
        this(type, nickname, roomCode, maxPlayers, rejoinToken, tileId, end, direction, autoVertical, null, null);
    }
}