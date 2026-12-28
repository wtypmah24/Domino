package com.domino.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class PlayerView {

    private final String playerId;
    private final String nickname;
    private final int seat;
    private final boolean host;
    private final boolean connected;
    private final boolean abandoned;
    private final int handSize;
    private final int matchPoints;
    private final boolean bot;
    private final String botTier;

    @JsonCreator
    public PlayerView(
            @JsonProperty("playerId") String playerId,
            @JsonProperty("nickname") String nickname,
            @JsonProperty("seat") int seat,
            @JsonProperty("host") boolean host,
            @JsonProperty("connected") boolean connected,
            @JsonProperty("abandoned") boolean abandoned,
            @JsonProperty("handSize") int handSize,
            @JsonProperty("matchPoints") int matchPoints,
            @JsonProperty("bot") boolean bot,
            @JsonProperty("botTier") String botTier
    ) {
        this.playerId = playerId;
        this.nickname = nickname;
        this.seat = seat;
        this.host = host;
        this.connected = connected;
        this.abandoned = abandoned;
        this.handSize = handSize;
        this.matchPoints = matchPoints;
        this.bot = bot;
        this.botTier = botTier;
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getNickname() {
        return nickname;
    }

    public int getSeat() {
        return seat;
    }

    public boolean isHost() {
        return host;
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isAbandoned() {
        return abandoned;
    }

    public int getHandSize() {
        return handSize;
    }

    public int getMatchPoints() {
        return matchPoints;
    }

    public boolean isBot() {
        return bot;
    }

    public String getBotTier() {
        return botTier;
    }

    public String playerId() {
        return playerId;
    }

    public String nickname() {
        return nickname;
    }

    public int seat() {
        return seat;
    }

    public boolean host() {
        return host;
    }

    public boolean connected() {
        return connected;
    }

    public boolean abandoned() {
        return abandoned;
    }

    public int handSize() {
        return handSize;
    }

    public int matchPoints() {
        return matchPoints;
    }

    public boolean bot() {
        return bot;
    }

    public String botTier() {
        return botTier;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerView that)) return false;
        return seat == that.seat
                && host == that.host
                && connected == that.connected
                && abandoned == that.abandoned
                && handSize == that.handSize
                && matchPoints == that.matchPoints
                && bot == that.bot
                && Objects.equals(playerId, that.playerId)
                && Objects.equals(nickname, that.nickname)
                && Objects.equals(botTier, that.botTier);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId, nickname, seat, host, connected,
                abandoned, handSize, matchPoints, bot, botTier);
    }

    @Override
    public String toString() {
        return "PlayerView{playerId='" + playerId + "', nickname='" + nickname
                + "', seat=" + seat + ", host=" + host + ", bot=" + bot + "}";
    }
}
