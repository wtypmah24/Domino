package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public final class ClientMessage {

    private final String type;
    private final String nickname;
    private final String roomCode;
    private final Integer maxPlayers;
    private final String rejoinToken;
    private final Integer tileId;
    private final String end;
    private final String direction;
    private final Boolean autoVertical;
    private final String botTier;
    private final String playerId;

    @JsonCreator
    public ClientMessage(
            @JsonProperty("type") String type,
            @JsonProperty("nickname") String nickname,
            @JsonProperty("roomCode") String roomCode,
            @JsonProperty("maxPlayers") Integer maxPlayers,
            @JsonProperty("rejoinToken") String rejoinToken,
            @JsonProperty("tileId") Integer tileId,
            @JsonProperty("end") String end,
            @JsonProperty("direction") String direction,
            @JsonProperty("autoVertical") Boolean autoVertical,
            @JsonProperty("botTier") String botTier,
            @JsonProperty("playerId") String playerId
    ) {
        this.type = type;
        this.nickname = nickname;
        this.roomCode = roomCode;
        this.maxPlayers = maxPlayers;
        this.rejoinToken = rejoinToken;
        this.tileId = tileId;
        this.end = end;
        this.direction = direction;
        this.autoVertical = autoVertical;
        this.botTier = botTier;
        this.playerId = playerId;
    }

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

    public String getType() {
        return type;
    }

    public String getNickname() {
        return nickname;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public Integer getMaxPlayers() {
        return maxPlayers;
    }

    public String getRejoinToken() {
        return rejoinToken;
    }

    public Integer getTileId() {
        return tileId;
    }

    public String getEnd() {
        return end;
    }

    public String getDirection() {
        return direction;
    }

    public Boolean getAutoVertical() {
        return autoVertical;
    }

    public String getBotTier() {
        return botTier;
    }

    public String getPlayerId() {
        return playerId;
    }

    public String type() {
        return type;
    }

    public String nickname() {
        return nickname;
    }

    public String roomCode() {
        return roomCode;
    }

    public Integer maxPlayers() {
        return maxPlayers;
    }

    public String rejoinToken() {
        return rejoinToken;
    }

    public Integer tileId() {
        return tileId;
    }

    public String end() {
        return end;
    }

    public String direction() {
        return direction;
    }

    public Boolean autoVertical() {
        return autoVertical;
    }

    public String botTier() {
        return botTier;
    }

    public String playerId() {
        return playerId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClientMessage that)) return false;
        return Objects.equals(type, that.type)
                && Objects.equals(nickname, that.nickname)
                && Objects.equals(roomCode, that.roomCode)
                && Objects.equals(maxPlayers, that.maxPlayers)
                && Objects.equals(rejoinToken, that.rejoinToken)
                && Objects.equals(tileId, that.tileId)
                && Objects.equals(end, that.end)
                && Objects.equals(direction, that.direction)
                && Objects.equals(autoVertical, that.autoVertical)
                && Objects.equals(botTier, that.botTier)
                && Objects.equals(playerId, that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, nickname, roomCode, maxPlayers, rejoinToken,
                tileId, end, direction, autoVertical, botTier, playerId);
    }

    @Override
    public String toString() {
        return "ClientMessage{type='" + type + "', roomCode='" + roomCode + "', nickname='" + nickname
                + "', tileId=" + tileId + ", end='" + end + "', direction='" + direction + "'}";
    }
}
