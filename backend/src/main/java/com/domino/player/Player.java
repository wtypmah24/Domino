package com.domino.player;

import com.domino.realtime.ClientConnection;

import java.time.Instant;

public final class Player {

    private final String id;
    private final String secret;
    private final String nickname;
    private final int seat;
    private final boolean bot;
    private final BotTier botTier;
    private boolean host;
    private boolean connected;
    private boolean abandoned;
    private int matchPoints;
    private Instant disconnectedAt;
    private ClientConnection connection;

    public Player(String id, String secret, String nickname, int seat, boolean host) {
        this(id, secret, nickname, seat, host, false, null);
    }

    public Player(String id, String secret, String nickname, int seat, boolean host, boolean bot, BotTier botTier) {
        this.id = id;
        this.secret = secret;
        this.nickname = nickname;
        this.seat = seat;
        this.bot = bot;
        this.botTier = botTier;
        this.host = !bot && host;
        this.connected = true;
    }

    public String id() {
        return id;
    }

    public String secret() {
        return secret;
    }

    public String nickname() {
        return nickname;
    }

    public int seat() {
        return seat;
    }

    public boolean bot() {
        return bot;
    }

    public BotTier botTier() {
        return botTier;
    }

    public boolean host() {
        return host;
    }

    public void setHost(boolean host) {
        this.host = !bot && host;
    }

    public boolean connected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = bot || connected;
    }

    public boolean abandoned() {
        return abandoned;
    }

    public void setAbandoned(boolean abandoned) {
        this.abandoned = abandoned;
    }

    public int matchPoints() {
        return matchPoints;
    }

    public void addMatchPoints(int points) {
        this.matchPoints += points;
    }

    public void resetMatchPoints() {
        this.matchPoints = 0;
    }

    public Instant disconnectedAt() {
        return disconnectedAt;
    }

    public void setDisconnectedAt(Instant disconnectedAt) {
        this.disconnectedAt = disconnectedAt;
    }

    public ClientConnection connection() {
        return connection;
    }

    public void setConnection(ClientConnection connection) {
        this.connection = bot ? null : connection;
    }
}