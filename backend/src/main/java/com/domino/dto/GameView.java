package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameView(
        String phase,
        String roomCode,
        String yourPlayerId,
        boolean youAreHost,
        int maxPlayers,
        int minPlayers,
        int boneyardCount,
        Integer leftEnd,
        Integer rightEnd,
        String leftDirection,
        String rightDirection,
        boolean leftAutoVertical,
        boolean rightAutoVertical,
        String currentPlayerId,
        boolean yourTurn,
        boolean turnPaused,
        String status,
        String scoringMode,
        int goatThreshold,
        boolean lowerScoreIsBetter,
        boolean matchOver,
        List<String> goatPlayerIds,
        List<PlayerView> players,
        List<TileView> yourHand,
        List<PlacedTileView> chain,
        ActionView actions,
        RoundView round,
        List<RevealedHandView> revealedHands
) {
}
