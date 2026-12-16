package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlayerView(
        String playerId,
        String nickname,
        int seat,
        boolean host,
        boolean connected,
        boolean abandoned,
        int handSize,
        int matchPoints,
        boolean bot,
        String botTier
) {
}
