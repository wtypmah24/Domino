package com.domino.room;

import com.domino.game.GameErrorCode;
import com.domino.game.GameException;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class RoomManager {

    private final ConcurrentHashMap<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final RoomCodes codes;
    private final int maxRooms;

    public RoomManager(RoomCodes codes, int maxRooms) {
        this.codes = codes;
        this.maxRooms = maxRooms;
    }

    public GameRoom create(int maxPlayers, Instant now) {
        if (rooms.size() >= maxRooms) {
            throw new GameException(GameErrorCode.ROOM_LIMIT, "The server is hosting too many rooms");
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            String code = codes.next();
            GameRoom room = new GameRoom(code, maxPlayers, now);
            if (rooms.putIfAbsent(code, room) == null) {
                return room;
            }
        }
        throw new GameException(GameErrorCode.ROOM_LIMIT, "Could not allocate a room code");
    }

    public Optional<GameRoom> find(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(rooms.get(code.trim().toUpperCase(Locale.ROOT)));
    }

    public void remove(String code) {
        rooms.remove(code);
    }

    public Collection<GameRoom> all() {
        return List.copyOf(rooms.values());
    }

    public int size() {
        return rooms.size();
    }
}
