package com.domino.room;

import com.domino.game.GameException;
import com.domino.game.GameErrorCode;
import com.domino.game.GameState;
import com.domino.player.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class GameRoom {

    private final String code;
    private final int maxPlayers;
    private final Object lock = new Object();
    private final List<Player> players = new ArrayList<>();
    private Instant lastActivity;
    private GameState game;
    private boolean scoreApplied;
    private boolean matchOver;
    private List<String> goatIds = List.of();

    public GameRoom(String code, int maxPlayers, Instant createdAt) {
        this.code = code;
        this.maxPlayers = maxPlayers;
        this.lastActivity = createdAt;
    }

    public String code() {
        return code;
    }

    public int maxPlayers() {
        return maxPlayers;
    }

    public Object lock() {
        return lock;
    }

    public List<Player> players() {
        return List.copyOf(players);
    }

    public Instant lastActivity() {
        return lastActivity;
    }

    public void touch(Instant when) {
        this.lastActivity = when;
    }

    public GameState game() {
        return game;
    }

    public void setGame(GameState game) {
        this.game = game;
    }

    public boolean scoreApplied() {
        return scoreApplied;
    }

    public void setScoreApplied(boolean scoreApplied) {
        this.scoreApplied = scoreApplied;
    }

    public boolean matchOver() {
        return matchOver;
    }

    public void setMatchOver(boolean matchOver) {
        this.matchOver = matchOver;
    }

    public List<String> goatIds() {
        return goatIds;
    }

    public void setGoatIds(List<String> goatIds) {
        this.goatIds = List.copyOf(goatIds);
    }

    public Optional<Player> find(String playerId) {
        return players.stream().filter(player -> player.id().equals(playerId)).findFirst();
    }

    public Player addPlayer(String nickname, boolean host, Instant now) {
        if (players.size() >= maxPlayers) {
            throw new GameException(GameErrorCode.ROOM_FULL, "This room is full");
        }
        boolean[] used = new boolean[maxPlayers];
        for (Player player : players) {
            if (player.seat() >= 0 && player.seat() < maxPlayers) {
                used[player.seat()] = true;
            }
        }
        int seat = 0;
        while (seat < maxPlayers && used[seat]) {
            seat++;
        }
        Player player = new Player(UUID.randomUUID().toString(), UUID.randomUUID().toString(), nickname, seat, host);
        players.add(player);
        this.lastActivity = now;
        return player;
    }

    public void removePlayer(Player player) {
        players.remove(player);
    }

    public void transferHost() {
        for (Player player : players) {
            player.setHost(false);
        }
        players.stream()
                .filter(player -> !player.abandoned())
                .min(Comparator.comparingInt(Player::seat))
                .ifPresent(player -> player.setHost(true));
    }
}
