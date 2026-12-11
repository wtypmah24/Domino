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
        String end
) {
}
