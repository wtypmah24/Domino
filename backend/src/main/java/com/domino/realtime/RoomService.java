package com.domino.realtime;

import com.ai.bot.DominoBot;
import com.ai.bot.GreedyBoardBot;
import com.ai.bot.GreedyHandBot;
import com.ai.bot.GreedyMaxBot;
import com.ai.bot.GreedyMinBot;
import com.ai.bot.MultiModeNnBot;
import com.ai.bot.RandomBot;
import com.ai.rl.nn.SimpleMlp;
import com.domino.config.DominoProperties;
import com.domino.dto.ActionView;
import com.domino.dto.ClientMessage;
import com.domino.dto.GameView;
import com.domino.dto.MoveView;
import com.domino.dto.PlacedTileView;
import com.domino.dto.PlayerView;
import com.domino.dto.RevealedHandView;
import com.domino.dto.RoundView;
import com.domino.dto.ServerEvent;
import com.domino.dto.TileView;
import com.domino.game.ChainDirection;
import com.domino.game.ChainEnd;
import com.domino.game.DominoTile;
import com.domino.game.GameEngine;
import com.domino.game.GameErrorCode;
import com.domino.game.GameException;
import com.domino.game.GamePhase;
import com.domino.game.GameRules;
import com.domino.game.GameState;
import com.domino.game.LegalMove;
import com.domino.game.PlayerState;
import com.domino.game.RoundEndReason;
import com.domino.game.RoundResult;
import com.domino.game.TileSet;
import com.domino.player.BotTier;
import com.domino.player.Player;
import com.domino.room.GameRoom;
import com.domino.room.RoomManager;
import com.domino.security.Names;
import com.domino.security.RateLimiter;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class RoomService implements DisposableBean {

    private static final int MIN_PLAYERS = 2;

    private record SessionBinding(String roomCode, String playerId) {
    }

    private record Delivery(ClientConnection connection, ServerEvent event) {
    }

    private final RoomManager roomManager;
    private final GameEngine gameEngine;
    private final RateLimiter rateLimiter;
    private final DominoProperties properties;
    private final Clock clock;
    private final Random random;
    private final Map<Integer, SimpleMlp> nnModels;
    private final ScheduledExecutorService botScheduler;
    private final ConcurrentHashMap<String, SessionBinding> bindings = new ConcurrentHashMap<>();

    @Autowired
    public RoomService(
            RoomManager roomManager,
            GameEngine gameEngine,
            RateLimiter rateLimiter,
            DominoProperties properties,
            Clock clock,
            Random random
    ) {
        this(roomManager, gameEngine, rateLimiter, properties, clock, random, resolveModelsDir(properties));
    }

    public RoomService(
            RoomManager roomManager,
            GameEngine gameEngine,
            RateLimiter rateLimiter,
            DominoProperties properties,
            Clock clock,
            Random random,
            Path modelsDir
    ) {
        this.roomManager = roomManager;
        this.gameEngine = gameEngine;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.clock = clock;
        this.random = random;
        this.nnModels = MultiModeNnBot.loadAvailableModels(modelsDir);
        this.botScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "domino-bot-turn");
            thread.setDaemon(true);
            return thread;
        });
    }

    private static Path resolveModelsDir(DominoProperties properties) {
        String configured = properties.getModelsDir();
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured.trim());
        }
        return MultiModeNnBot.resolveDefaultModelsDir();
    }

    @Override
    public void destroy() {
        botScheduler.shutdownNow();
    }

    public void handle(ClientConnection connection, ClientMessage message) {
        if (!rateLimiter.allow(connection.id())) {
            connection.send(ServerEvent.error(GameErrorCode.RATE_LIMIT.name(), "Too many requests; please slow down"));
            return;
        }
        if (message == null || message.type() == null || message.type().isBlank()) {
            connection.send(ServerEvent.error(GameErrorCode.INVALID_MESSAGE.name(), "Message type is required"));
            return;
        }
        String type = message.type().trim().toUpperCase(Locale.ROOT);
        try {
            switch (type) {
                case "CREATE_ROOM" -> createRoom(connection, message);
                case "JOIN_ROOM" -> joinRoom(connection, message);
                case "ADD_BOT" -> addBot(connection, message);
                case "REMOVE_BOT" -> removeBot(connection, message);
                case "RECONNECT" -> reconnect(connection, message);
                case "LEAVE_ROOM" -> leaveRoom(connection);
                case "START_GAME" -> startGame(connection);
                case "PLAY_TILE" -> playTile(connection, message);
                case "SET_CHAIN_DIRECTION" -> setChainDirection(connection, message);
                case "DRAW_TILE" -> drawTile(connection);
                case "PASS_TURN" -> passTurn(connection);
                default -> throw new GameException(GameErrorCode.UNKNOWN_TYPE, "Unsupported event type: " + type);
            }
        } catch (GameException ex) {
            connection.send(ServerEvent.error(ex.code().name(), ex.getMessage()));
        }
    }

    public void onDisconnect(ClientConnection connection) {
        rateLimiter.forget(connection.id());
        SessionBinding binding = bindings.remove(connection.id());
        if (binding == null) {
            return;
        }
        GameRoom room = roomManager.find(binding.roomCode()).orElse(null);
        if (room == null) {
            return;
        }
        List<Delivery> deliveries;
        Instant now = clock.instant();
        synchronized (room.lock()) {
            Player player = room.find(binding.playerId()).orElse(null);
            if (player == null || player.bot() || player.connection() != connection) {
                return;
            }
            player.setConnection(null);
            player.setConnected(false);
            player.setDisconnectedAt(now);
            room.touch(now);
            deliveries = broadcastDeliveries(room, "PLAYER_DISCONNECTED", player.id());
        }
        deliver(deliveries);
    }

    public void sweepExpired() {
        Instant now = clock.instant();
        Duration awayGrace = Duration.ofSeconds(properties.getAwayGraceSeconds());
        Duration roomTtl = Duration.ofMinutes(properties.getRoomTtlMinutes());

        for (GameRoom room : roomManager.all()) {
            List<Delivery> deliveries = new ArrayList<>();
            long turnTokenToSchedule = -1L;
            synchronized (room.lock()) {
                boolean hasConnectedHuman = room.players().stream()
                        .anyMatch(p -> !p.bot() && p.connected());
                boolean expiredTtl = room.lastActivity().plus(roomTtl).isBefore(now);
                boolean allHumansInactive = !room.players().isEmpty()
                        && !hasConnectedHuman
                        && room.lastActivity().plus(awayGrace).isBefore(now);
                if (expiredTtl || allHumansInactive) {
                    room.nextTurnToken();
                    for (Player player : room.players()) {
                        ClientConnection conn = player.connection();
                        if (conn != null) {
                            bindings.remove(conn.id());
                            conn.close(4000, "Room expired");
                        }
                    }
                    roomManager.remove(room.code());
                    continue;
                }

                List<Player> timedOut = room.players().stream()
                        .filter(p -> !p.bot() && !p.connected() && !p.abandoned() && p.disconnectedAt() != null)
                        .filter(p -> p.disconnectedAt().plus(awayGrace).isBefore(now))
                        .toList();
                for (Player away : timedOut) {
                    if (room.game() == null || room.game().phase() == GamePhase.FINISHED) {
                        room.removePlayer(away);
                        if (away.host()) {
                            room.transferHost();
                        }
                        if (!hasAnyHuman(room)) {
                            room.nextTurnToken();
                            roomManager.remove(room.code());
                            break;
                        }
                        deliveries.addAll(broadcastDeliveries(room, "PLAYER_LEFT", away.id()));
                    } else {
                        away.setAbandoned(true);
                        if (away.host()) {
                            room.transferHost();
                        }
                        gameEngine.abandon(room.game(), away.id());
                        if (!hasAnyActiveHuman(room)) {
                            room.nextTurnToken();
                            roomManager.remove(room.code());
                            break;
                        }
                        long token = room.nextTurnToken();
                        if (room.game().phase() == GamePhase.FINISHED) {
                            applyScoringIfNeeded(room);
                            deliveries.addAll(broadcastDeliveries(room, "ROUND_FINISHED", away.id()));
                            turnTokenToSchedule = -1L;
                        } else {
                            deliveries.addAll(broadcastDeliveries(room, "PLAYER_LEFT", away.id()));
                            turnTokenToSchedule = token;
                        }
                    }
                    room.touch(now);
                }
            }
            deliver(deliveries);
            if (turnTokenToSchedule >= 0) {
                scheduleBotTurnIfNeeded(room, turnTokenToSchedule);
            }
        }
    }

    private void createRoom(ClientConnection connection, ClientMessage message) {
        if (bindings.containsKey(connection.id())) {
            throw new GameException(GameErrorCode.ALREADY_IN_ROOM, "You are already in a room");
        }
        String nickname = Names.clean(message.nickname());
        int maxPlayers = message.maxPlayers() == null ? 4 : message.maxPlayers();
        if (maxPlayers < 2 || maxPlayers > 4) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Room capacity must be 2, 3, or 4 players");
        }
        Instant now = clock.instant();
        GameRoom room = roomManager.create(maxPlayers, now);
        Delivery delivery;
        synchronized (room.lock()) {
            Player host = room.addPlayer(nickname, true, now);
            host.setConnection(connection);
            bindings.put(connection.id(), new SessionBinding(room.code(), host.id()));
            delivery = new Delivery(
                    connection,
                    ServerEvent.withRejoinToken("ROOM_CREATED", host.secret(), host.id(), projectView(room, host))
            );
        }
        deliver(List.of(delivery));
    }

    private void joinRoom(ClientConnection connection, ClientMessage message) {
        if (bindings.containsKey(connection.id())) {
            throw new GameException(GameErrorCode.ALREADY_IN_ROOM, "You are already in a room");
        }
        String nickname = Names.clean(message.nickname());
        GameRoom room = roomManager.find(message.roomCode())
                .orElseThrow(() -> new GameException(GameErrorCode.ROOM_NOT_FOUND, "Room not found"));

        Instant now = clock.instant();
        List<Delivery> deliveries = new ArrayList<>();
        synchronized (room.lock()) {
            if (room.game() != null) {
                throw new GameException(GameErrorCode.ALREADY_STARTED, "This game has already started");
            }
            boolean nameTaken = room.players().stream()
                    .anyMatch(existing -> existing.nickname().equalsIgnoreCase(nickname));
            if (nameTaken) {
                throw new GameException(GameErrorCode.INVALID_NAME, "That nickname is already taken in this room");
            }
            Player joined = room.addPlayer(nickname, false, now);
            joined.setConnection(connection);
            bindings.put(connection.id(), new SessionBinding(room.code(), joined.id()));

            for (Player member : room.players()) {
                ClientConnection target = member.connection();
                if (target == null || !member.connected()) {
                    continue;
                }
                if (member.id().equals(joined.id())) {
                    deliveries.add(new Delivery(
                            target,
                            ServerEvent.withRejoinToken("PLAYER_JOINED", joined.secret(), joined.id(), projectView(room, member))
                    ));
                } else {
                    deliveries.add(new Delivery(
                            target,
                            ServerEvent.withActor("PLAYER_JOINED", joined.id(), projectView(room, member))
                    ));
                }
            }
        }
        deliver(deliveries);
    }

    private void addBot(ClientConnection connection, ClientMessage message) {
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        BotTier tier = parseBotTier(message.botTier());
        Instant now = clock.instant();
        List<Delivery> deliveries;
        synchronized (room.lock()) {
            Player actor = requirePlayer(room, binding.playerId());
            if (!actor.host()) {
                throw new GameException(GameErrorCode.NOT_HOST, "Only the host can add AI bots");
            }
            if (room.game() != null && room.game().phase() != GamePhase.FINISHED) {
                throw new GameException(GameErrorCode.ALREADY_STARTED, "Cannot add bots while a round is in progress");
            }
            if (room.players().size() >= room.maxPlayers()) {
                throw new GameException(GameErrorCode.ROOM_FULL, "This room is full");
            }
            if (tier == BotTier.ALPHA_PLUS && !supportsAlphaPlusCapacity(room.maxPlayers())) {
                throw new GameException(
                        GameErrorCode.BOT_UNAVAILABLE,
                        "Alpha-Plus AI weights are not available on this server"
                );
            }
            String nickname = nextBotNickname(room, tier);
            Player bot = room.addBot(nickname, tier, now);
            room.touch(now);
            deliveries = broadcastDeliveries(room, "PLAYER_JOINED", bot.id());
        }
        deliver(deliveries);
    }

    private void removeBot(ClientConnection connection, ClientMessage message) {
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        if (message.playerId() == null || message.playerId().isBlank()) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Bot playerId is required");
        }
        String targetId = message.playerId().trim();
        Instant now = clock.instant();
        List<Delivery> deliveries;
        synchronized (room.lock()) {
            Player actor = requirePlayer(room, binding.playerId());
            if (!actor.host()) {
                throw new GameException(GameErrorCode.NOT_HOST, "Only the host can remove AI bots");
            }
            if (room.game() != null && room.game().phase() != GamePhase.FINISHED) {
                throw new GameException(GameErrorCode.ALREADY_STARTED, "Cannot remove bots while a round is in progress");
            }
            Player target = room.find(targetId)
                    .orElseThrow(() -> new GameException(GameErrorCode.NOT_IN_ROOM, "Player is not in this room"));
            if (!target.bot()) {
                throw new GameException(GameErrorCode.INVALID_MESSAGE, "Only AI bots can be removed");
            }
            room.removePlayer(target);
            room.touch(now);
            deliveries = broadcastDeliveries(room, "PLAYER_LEFT", target.id());
        }
        deliver(deliveries);
    }

    private void reconnect(ClientConnection connection, ClientMessage message) {
        if (bindings.containsKey(connection.id())) {
            throw new GameException(GameErrorCode.ALREADY_IN_ROOM, "You are already connected to a room");
        }
        if (message.roomCode() == null || message.roomCode().isBlank()
                || message.rejoinToken() == null || message.rejoinToken().isBlank()) {
            throw new GameException(GameErrorCode.RECONNECT_FAILED, "Room code and rejoin token are required");
        }
        GameRoom room = roomManager.find(message.roomCode())
                .orElseThrow(() -> new GameException(GameErrorCode.ROOM_NOT_FOUND, "Room not found or expired"));

        Instant now = clock.instant();
        ClientConnection staleConnection = null;
        List<Delivery> deliveries = new ArrayList<>();
        long turnTokenToSchedule = -1L;
        synchronized (room.lock()) {
            String token = message.rejoinToken().trim();
            Player player = room.players().stream()
                    .filter(p -> !p.bot() && p.secret().equals(token))
                    .findFirst()
                    .orElseThrow(() -> new GameException(GameErrorCode.RECONNECT_FAILED, "Invalid reconnection token"));
            if (player.abandoned()) {
                throw new GameException(GameErrorCode.RECONNECT_FAILED, "Your seat timed out and cannot be resumed");
            }
            if (player.connection() != null && player.connection() != connection) {
                staleConnection = player.connection();
                bindings.remove(staleConnection.id());
            }
            player.setConnection(connection);
            player.setConnected(true);
            player.setDisconnectedAt(null);
            room.touch(now);
            bindings.put(connection.id(), new SessionBinding(room.code(), player.id()));
            if (room.game() != null && room.game().phase() == GamePhase.PLAYING) {
                turnTokenToSchedule = room.nextTurnToken();
            }

            for (Player member : room.players()) {
                ClientConnection target = member.connection();
                if (target == null || !member.connected()) {
                    continue;
                }
                if (member.id().equals(player.id())) {
                    deliveries.add(new Delivery(
                            target,
                            ServerEvent.withRejoinToken("PLAYER_RECONNECTED", player.secret(), player.id(), projectView(room, member))
                    ));
                } else {
                    deliveries.add(new Delivery(
                            target,
                            ServerEvent.withActor("PLAYER_RECONNECTED", player.id(), projectView(room, member))
                    ));
                }
            }
        }
        if (staleConnection != null && staleConnection.isOpen()) {
            staleConnection.close(4001, "Session resumed on another connection");
        }
        deliver(deliveries);
        if (turnTokenToSchedule >= 0) {
            scheduleBotTurnIfNeeded(room, turnTokenToSchedule);
        }
    }

    private void leaveRoom(ClientConnection connection) {
        SessionBinding binding = bindings.remove(connection.id());
        if (binding == null) {
            throw new GameException(GameErrorCode.NOT_IN_ROOM, "You are not in a room");
        }
        GameRoom room = roomManager.find(binding.roomCode()).orElse(null);
        if (room == null) {
            connection.send(ServerEvent.withActor("PLAYER_LEFT", binding.playerId(), null));
            return;
        }
        Instant now = clock.instant();
        List<Delivery> deliveries = new ArrayList<>();
        long turnTokenToSchedule = -1L;
        synchronized (room.lock()) {
            Player player = room.find(binding.playerId()).orElse(null);
            if (player == null) {
                connection.send(ServerEvent.withActor("PLAYER_LEFT", binding.playerId(), null));
                return;
            }
            player.setConnection(null);
            player.setConnected(false);
            player.setDisconnectedAt(now);
            room.touch(now);

            deliveries.add(new Delivery(connection, ServerEvent.withActor("PLAYER_LEFT", player.id(), null)));

            if (room.game() == null || room.game().phase() == GamePhase.FINISHED) {
                room.removePlayer(player);
                if (!hasAnyHuman(room)) {
                    room.nextTurnToken();
                    roomManager.remove(room.code());
                } else {
                    if (player.host()) {
                        room.transferHost();
                    }
                    deliveries.addAll(broadcastDeliveries(room, "PLAYER_LEFT", player.id()));
                }
            } else {
                player.setAbandoned(true);
                if (player.host()) {
                    room.transferHost();
                }
                gameEngine.abandon(room.game(), player.id());
                long token = room.nextTurnToken();
                if (!hasAnyActiveHuman(room)) {
                    roomManager.remove(room.code());
                } else if (room.game().phase() == GamePhase.FINISHED) {
                    applyScoringIfNeeded(room);
                    deliveries.addAll(broadcastDeliveries(room, "ROUND_FINISHED", player.id()));
                } else {
                    deliveries.addAll(broadcastDeliveries(room, "PLAYER_LEFT", player.id()));
                    turnTokenToSchedule = token;
                }
            }
        }
        deliver(deliveries);
        if (turnTokenToSchedule >= 0) {
            scheduleBotTurnIfNeeded(room, turnTokenToSchedule);
        }
    }

    private void startGame(ClientConnection connection) {
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        Instant now = clock.instant();
        List<Delivery> deliveries;
        long turnToken;
        synchronized (room.lock()) {
            Player actor = requirePlayer(room, binding.playerId());
            if (!actor.host()) {
                throw new GameException(GameErrorCode.NOT_HOST, "Only the host can start the game");
            }
            if (room.game() != null) {
                if (room.game().phase() != GamePhase.FINISHED) {
                    throw new GameException(GameErrorCode.ALREADY_STARTED, "The round is already in progress");
                }
                for (Player existing : room.players()) {
                    if (existing.abandoned()) {
                        room.removePlayer(existing);
                    }
                }
                if (room.matchOver()) {
                    for (Player existing : room.players()) {
                        existing.resetMatchPoints();
                    }
                    room.setMatchOver(false);
                    room.setGoatIds(List.of());
                }
            }
            List<Player> seated = room.players().stream()
                    .sorted(Comparator.comparingInt(Player::seat))
                    .toList();
            if (seated.size() < MIN_PLAYERS) {
                throw new GameException(GameErrorCode.NOT_ENOUGH_PLAYERS, "Need at least 2 players to start");
            }
            boolean hasAlphaPlus = seated.stream().anyMatch(p -> p.bot() && p.botTier() == BotTier.ALPHA_PLUS);
            if (hasAlphaPlus && !nnModels.containsKey(seated.size())) {
                throw new GameException(
                        GameErrorCode.BOT_UNAVAILABLE,
                        "Alpha-Plus AI weights are not available for " + seated.size() + " players"
                );
            }
            boolean someoneAway = seated.stream().anyMatch(p -> !p.bot() && !p.connected());
            if (someoneAway) {
                throw new GameException(GameErrorCode.PLAYER_AWAY, "Wait for disconnected players to reconnect before starting");
            }
            List<String> playerIds = seated.stream().map(Player::id).toList();
            room.roundTracker().reset(playerIds);
            GameState state = gameEngine.start(playerIds, random);
            room.setGame(state);
            room.setScoreApplied(false);
            room.touch(now);
            turnToken = room.nextTurnToken();
            deliveries = broadcastDeliveries(room, "GAME_STARTED", actor.id());
        }
        deliver(deliveries);
        scheduleBotTurnIfNeeded(room, turnToken);
    }

    private void playTile(ClientConnection connection, ClientMessage message) {
        if (message.tileId() == null) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Tile id is required");
        }
        ChainEnd end = parseChainEnd(message.end());
        ChainDirection direction = parseChainDirection(message.direction(), false);
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        Instant now = clock.instant();
        List<Delivery> deliveries;
        long turnTokenToSchedule = -1L;
        synchronized (room.lock()) {
            GameState game = requireActiveGame(room);
            Player actor = requirePlayer(room, binding.playerId());
            gameEngine.play(game, actor.id(), message.tileId(), end, direction, message.autoVertical());
            room.touch(now);
            long token = room.nextTurnToken();
            if (game.phase() == GamePhase.FINISHED) {
                applyScoringIfNeeded(room);
                deliveries = broadcastDeliveries(room, "ROUND_FINISHED", actor.id());
            } else {
                deliveries = broadcastDeliveries(room, "GAME_STATE_UPDATED", actor.id());
                turnTokenToSchedule = token;
            }
        }
        deliver(deliveries);
        if (turnTokenToSchedule >= 0) {
            scheduleBotTurnIfNeeded(room, turnTokenToSchedule);
        }
    }

    private void setChainDirection(ClientConnection connection, ClientMessage message) {
        ChainEnd end = parseChainEnd(message.end());
        if (end == null) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "End must be LEFT or RIGHT");
        }
        ChainDirection direction = parseChainDirection(message.direction(), true);
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        Instant now = clock.instant();
        List<Delivery> deliveries;
        synchronized (room.lock()) {
            GameState game = requireActiveGame(room);
            Player actor = requirePlayer(room, binding.playerId());
            gameEngine.setChainDirection(game, actor.id(), end, direction);
            room.touch(now);
            deliveries = broadcastDeliveries(room, "GAME_STATE_UPDATED", actor.id());
        }
        deliver(deliveries);
    }

    private void drawTile(ClientConnection connection) {
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        Instant now = clock.instant();
        List<Delivery> deliveries = new ArrayList<>();
        long turnTokenToSchedule = -1L;
        synchronized (room.lock()) {
            GameState game = requireActiveGame(room);
            Player actor = requirePlayer(room, binding.playerId());
            DominoTile drawn = gameEngine.draw(game, actor.id());
            room.touch(now);
            long token = room.nextTurnToken();

            TileView drawnView = new TileView(drawn.id(), drawn.a(), drawn.b());
            for (Player member : room.players()) {
                ClientConnection target = member.connection();
                if (target == null || !member.connected()) {
                    continue;
                }
                TileView visibleDrawn = member.id().equals(actor.id()) ? drawnView : null;
                deliveries.add(new Delivery(
                        target,
                        ServerEvent.tileDrawn(actor.id(), visibleDrawn, projectView(room, member))
                ));
            }
            if (game.phase() == GamePhase.FINISHED) {
                applyScoringIfNeeded(room);
                deliveries.addAll(broadcastDeliveries(room, "ROUND_FINISHED", actor.id()));
            } else {
                turnTokenToSchedule = token;
            }
        }
        deliver(deliveries);
        if (turnTokenToSchedule >= 0) {
            scheduleBotTurnIfNeeded(room, turnTokenToSchedule);
        }
    }

    private void passTurn(ClientConnection connection) {
        SessionBinding binding = requireBinding(connection);
        GameRoom room = requireRoom(binding.roomCode());
        Instant now = clock.instant();
        List<Delivery> deliveries;
        long turnTokenToSchedule = -1L;
        synchronized (room.lock()) {
            GameState game = requireActiveGame(room);
            Player actor = requirePlayer(room, binding.playerId());
            boolean wasOpen = game.chainOpen();
            int prevLeft = game.leftEnd();
            int prevRight = game.rightEnd();
            gameEngine.pass(game, actor.id());
            if (wasOpen) {
                room.roundTracker().recordPass(actor.id(), prevLeft, prevRight);
            }
            room.touch(now);
            long token = room.nextTurnToken();
            if (game.phase() == GamePhase.FINISHED) {
                applyScoringIfNeeded(room);
                deliveries = broadcastDeliveries(room, "ROUND_FINISHED", actor.id());
            } else {
                deliveries = broadcastDeliveries(room, "TURN_CHANGED", actor.id());
                turnTokenToSchedule = token;
            }
        }
        deliver(deliveries);
        if (turnTokenToSchedule >= 0) {
            scheduleBotTurnIfNeeded(room, turnTokenToSchedule);
        }
    }

    private void scheduleBotTurnIfNeeded(GameRoom room, long expectedToken) {
        boolean shouldSchedule;
        synchronized (room.lock()) {
            shouldSchedule = isBotTurnReady(room, expectedToken);
        }
        if (!shouldSchedule || botScheduler.isShutdown()) {
            return;
        }
        long delayMs = Math.max(0L, properties.getBotTurnDelayMillis());
        botScheduler.schedule(() -> executeBotTurn(room, expectedToken), delayMs, TimeUnit.MILLISECONDS);
    }

    private void executeBotTurn(GameRoom room, long expectedToken) {
        List<Delivery> deliveries = new ArrayList<>();
        long nextTokenToSchedule = -1L;
        Instant now = clock.instant();
        synchronized (room.lock()) {
            if (!isBotTurnReady(room, expectedToken)) {
                return;
            }
            GameState game = room.game();
            Player botPlayer = room.find(game.currentPlayerId()).orElse(null);
            if (botPlayer == null || !botPlayer.bot() || botPlayer.abandoned()) {
                return;
            }

            List<LegalMove> moves = gameEngine.legalMoves(game, botPlayer.id());
            if (!moves.isEmpty()) {
                DominoBot bot = createBotInstance(room, botPlayer);
                bot.makeTurn(game, botPlayer.id());
                room.touch(now);
                long nextToken = room.nextTurnToken();
                if (game.phase() == GamePhase.FINISHED) {
                    applyScoringIfNeeded(room);
                    deliveries.addAll(broadcastDeliveries(room, "ROUND_FINISHED", botPlayer.id()));
                } else {
                    deliveries.addAll(broadcastDeliveries(room, "GAME_STATE_UPDATED", botPlayer.id()));
                    nextTokenToSchedule = nextToken;
                }
            } else if (game.boneyardCount() > 0) {
                gameEngine.draw(game, botPlayer.id());
                room.touch(now);
                long nextToken = room.nextTurnToken();
                for (Player member : room.players()) {
                    ClientConnection target = member.connection();
                    if (target == null || !member.connected()) {
                        continue;
                    }
                    deliveries.add(new Delivery(
                            target,
                            ServerEvent.tileDrawn(botPlayer.id(), null, projectView(room, member))
                    ));
                }
                if (game.phase() == GamePhase.FINISHED) {
                    applyScoringIfNeeded(room);
                    deliveries.addAll(broadcastDeliveries(room, "ROUND_FINISHED", botPlayer.id()));
                } else {
                    nextTokenToSchedule = nextToken;
                }
            } else {
                boolean wasOpen = game.chainOpen();
                int prevLeft = game.leftEnd();
                int prevRight = game.rightEnd();
                gameEngine.pass(game, botPlayer.id());
                if (wasOpen) {
                    room.roundTracker().recordPass(botPlayer.id(), prevLeft, prevRight);
                }
                room.touch(now);
                long nextToken = room.nextTurnToken();
                if (game.phase() == GamePhase.FINISHED) {
                    applyScoringIfNeeded(room);
                    deliveries.addAll(broadcastDeliveries(room, "ROUND_FINISHED", botPlayer.id()));
                } else {
                    deliveries.addAll(broadcastDeliveries(room, "TURN_CHANGED", botPlayer.id()));
                    nextTokenToSchedule = nextToken;
                }
            }
        }
        deliver(deliveries);
        if (nextTokenToSchedule >= 0) {
            scheduleBotTurnIfNeeded(room, nextTokenToSchedule);
        }
    }

    private boolean isBotTurnReady(GameRoom room, long expectedToken) {
        if (roomManager.find(room.code()).orElse(null) != room) {
            return false;
        }
        if (room.turnToken() != expectedToken) {
            return false;
        }
        GameState game = room.game();
        if (game == null || game.phase() != GamePhase.PLAYING) {
            return false;
        }
        boolean hasConnectedHuman = room.players().stream()
                .anyMatch(p -> !p.bot() && p.connected() && !p.abandoned());
        if (!hasConnectedHuman) {
            return false;
        }
        Player current = room.find(game.currentPlayerId()).orElse(null);
        return current != null && current.bot() && !current.abandoned();
    }

    private boolean supportsAlphaPlusCapacity(int maxPlayers) {
        if (maxPlayers < 2 || maxPlayers > 4) {
            return false;
        }
        for (int count = 2; count <= maxPlayers; count++) {
            if (!nnModels.containsKey(count)) {
                return false;
            }
        }
        return true;
    }

    private DominoBot createBotInstance(GameRoom room, Player botPlayer) {
        BotTier tier = botPlayer.botTier();
        if (tier == null) {
            throw new IllegalStateException("Bot player has no tier: " + botPlayer.id());
        }
        return switch (tier) {
            case ALPHA_PLUS -> {
                Map<String, Integer> scores = new LinkedHashMap<>();
                for (Player member : room.players()) {
                    scores.put(member.id(), member.matchPoints());
                }
                yield new MultiModeNnBot(
                        gameEngine,
                        nnModels,
                        random,
                        room.roundTracker(),
                        scores
                );
            }
            case BETA_PLUS -> new GreedyBoardBot(gameEngine);
            case GAMMA -> new GreedyHandBot(gameEngine);
            case DELTA -> new GreedyMaxBot(gameEngine);
            case EPSILON -> new RandomBot(gameEngine, random);
            case EPSILON_MINUS -> new GreedyMinBot(gameEngine);
        };
    }

    private BotTier parseBotTier(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Bot tier is required");
        }
        try {
            return BotTier.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Unsupported bot tier: " + raw);
        }
    }

    private String nextBotNickname(GameRoom room, BotTier tier) {
        String base = tier.defaultNickname();
        String candidate = base;
        int suffix = 2;
        while (isNicknameTaken(room, candidate)) {
            candidate = base + " #" + suffix++;
        }
        return candidate;
    }

    private boolean isNicknameTaken(GameRoom room, String nickname) {
        return room.players().stream()
                .anyMatch(existing -> existing.nickname().equalsIgnoreCase(nickname));
    }

    private boolean hasAnyHuman(GameRoom room) {
        return room.players().stream().anyMatch(p -> !p.bot());
    }

    private boolean hasAnyActiveHuman(GameRoom room) {
        return room.players().stream().anyMatch(p -> !p.bot() && !p.abandoned());
    }

    private SessionBinding requireBinding(ClientConnection connection) {
        SessionBinding binding = bindings.get(connection.id());
        if (binding == null) {
            throw new GameException(GameErrorCode.NOT_IN_ROOM, "You are not in a room");
        }
        return binding;
    }

    private GameRoom requireRoom(String roomCode) {
        return roomManager.find(roomCode)
                .orElseThrow(() -> new GameException(GameErrorCode.ROOM_NOT_FOUND, "Room not found"));
    }

    private Player requirePlayer(GameRoom room, String playerId) {
        return room.find(playerId)
                .orElseThrow(() -> new GameException(GameErrorCode.NOT_IN_ROOM, "Player is not in this room"));
    }

    private GameState requireActiveGame(GameRoom room) {
        GameState game = room.game();
        if (game == null) {
            throw new GameException(GameErrorCode.ILLEGAL_MOVE, "The game has not started yet");
        }
        return game;
    }

    private ChainEnd parseChainEnd(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "LEFT" -> ChainEnd.LEFT;
            case "RIGHT" -> ChainEnd.RIGHT;
            default -> throw new GameException(GameErrorCode.INVALID_MESSAGE, "End must be LEFT or RIGHT");
        };
    }

    private ChainDirection parseChainDirection(String raw, boolean required) {
        if (raw == null || raw.isBlank()) {
            if (required) {
                throw new GameException(GameErrorCode.INVALID_MESSAGE, "Direction must be UP, DOWN, LEFT, or RIGHT");
            }
            return null;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "UP", "U" -> ChainDirection.UP;
            case "DOWN", "D" -> ChainDirection.DOWN;
            case "LEFT", "L" -> ChainDirection.LEFT;
            case "RIGHT", "R" -> ChainDirection.RIGHT;
            default ->
                    throw new GameException(GameErrorCode.INVALID_MESSAGE, "Direction must be UP, DOWN, LEFT, or RIGHT");
        };
    }

    private void applyScoringIfNeeded(GameRoom room) {
        GameState game = room.game();
        if (room.scoreApplied() || game == null || game.result() == null) {
            return;
        }
        RoundResult result = game.result();
        for (Map.Entry<String, Integer> entry : result.penaltiesAwarded().entrySet()) {
            room.find(entry.getKey()).ifPresent(player -> player.addMatchPoints(entry.getValue()));
        }
        GameRules rules = gameEngine.rules();
        if (rules.lowerScoreIsBetter()) {
            List<String> goats = room.players().stream()
                    .filter(p -> p.matchPoints() >= rules.goatThreshold())
                    .map(Player::id)
                    .toList();
            room.setGoatIds(goats);
            if (!goats.isEmpty() && rules.endMatchAtGoat()) {
                room.setMatchOver(true);
            }
        } else {
            room.setGoatIds(List.of());
            boolean reached = room.players().stream()
                    .anyMatch(p -> p.matchPoints() >= rules.goatThreshold());
            if (reached && rules.endMatchAtGoat()) {
                room.setMatchOver(true);
            }
        }
        room.setScoreApplied(true);
    }

    private List<Delivery> broadcastDeliveries(GameRoom room, String eventType, String actorPlayerId) {
        List<Delivery> deliveries = new ArrayList<>();
        for (Player member : room.players()) {
            ClientConnection target = member.connection();
            if (target == null || !member.connected()) {
                continue;
            }
            deliveries.add(new Delivery(
                    target,
                    ServerEvent.withActor(eventType, actorPlayerId, projectView(room, member))
            ));
        }
        return deliveries;
    }

    private void deliver(List<Delivery> deliveries) {
        for (Delivery delivery : deliveries) {
            if (delivery.connection().isOpen()) {
                delivery.connection().send(delivery.event());
            }
        }
    }

    private GameView projectView(GameRoom room, Player viewer) {
        GameState game = room.game();
        GameRules rules = gameEngine.rules();
        String phase = game == null ? "LOBBY" : game.phase().name();

        List<Player> sortedPlayers = room.players().stream()
                .sorted(Comparator.comparingInt(Player::seat))
                .toList();

        List<PlayerView> playerViews = sortedPlayers.stream()
                .map(p -> new PlayerView(
                        p.id(),
                        p.nickname(),
                        p.seat(),
                        p.host(),
                        p.connected(),
                        p.abandoned(),
                        game == null ? 0 : safeHandSize(game, p.id()),
                        p.matchPoints(),
                        p.bot(),
                        p.botTier() == null ? null : p.botTier().name()
                ))
                .toList();

        boolean turnPaused = false;
        String currentPlayerId = null;
        if (game != null && game.phase() == GamePhase.PLAYING) {
            currentPlayerId = game.currentPlayerId();
            String currentId = currentPlayerId;
            turnPaused = room.find(currentId)
                    .map(p -> !p.bot() && !p.connected() && !p.abandoned())
                    .orElse(false);
        }
        boolean yourTurn = currentPlayerId != null && currentPlayerId.equals(viewer.id()) && !turnPaused;

        List<TileView> yourHand = game == null
                ? List.of()
                : game.player(viewer.id()).hand().stream()
                .map(t -> new TileView(t.id(), t.a(), t.b()))
                .toList();

        List<PlacedTileView> chain = game == null
                ? List.of()
                : game.chain().stream()
                .map(pt -> new PlacedTileView(
                        pt.tileId(),
                        pt.leftValue(),
                        pt.rightValue(),
                        pt.doublet(),
                        pt.direction() == null ? null : pt.direction().name()
                ))
                .toList();

        List<MoveView> legalMoves = yourTurn
                ? gameEngine.legalMoves(game, viewer.id()).stream()
                .map(m -> new MoveView(m.tileId(), m.end() == null ? null : m.end().name()))
                .toList()
                : List.of();

        int activeCount = (int) sortedPlayers.stream().filter(p -> !p.abandoned()).count();
        boolean allActiveConnected = sortedPlayers.stream()
                .filter(p -> !p.abandoned())
                .allMatch(Player::connected);
        boolean canStart = viewer.host() && allActiveConnected && activeCount >= MIN_PLAYERS
                && (game == null || game.phase() == GamePhase.FINISHED);
        boolean canDraw = yourTurn && legalMoves.isEmpty() && game.boneyardCount() > 0;
        boolean canPass = yourTurn && legalMoves.isEmpty() && game.boneyardCount() == 0;
        ActionView actions = new ActionView(canStart, canDraw, canPass, legalMoves);

        RoundView roundView = null;
        List<RevealedHandView> revealedHands = null;
        if (game != null && game.phase() == GamePhase.FINISHED && game.result() != null) {
            RoundResult res = game.result();
            String summary = buildRoundSummary(room, res);
            roundView = new RoundView(
                    res.reason().name(),
                    res.tie(),
                    res.winnerIds(),
                    res.remainingPips(),
                    res.penaltiesAwarded(),
                    summary
            );
            revealedHands = sortedPlayers.stream()
                    .map(p -> {
                        PlayerState ps = game.player(p.id());
                        List<TileView> tiles = ps.hand().stream()
                                .map(t -> new TileView(t.id(), t.a(), t.b()))
                                .toList();
                        return new RevealedHandView(p.id(), tiles, ps.pips());
                    })
                    .toList();
        }

        String status = buildStatus(room, game, viewer, yourTurn, turnPaused, roundView);

        return new GameView(
                phase,
                room.code(),
                viewer.id(),
                viewer.host(),
                room.maxPlayers(),
                MIN_PLAYERS,
                game == null ? 0 : game.boneyardCount(),
                game != null && game.chainOpen() ? game.leftEnd() : null,
                game != null && game.chainOpen() ? game.rightEnd() : null,
                game != null && game.chainOpen() ? game.leftDirection().name() : null,
                game != null && game.chainOpen() ? game.rightDirection().name() : null,
                game != null && game.chainOpen() && game.leftAutoVertical(),
                game != null && game.chainOpen() && game.rightAutoVertical(),
                currentPlayerId,
                yourTurn,
                turnPaused,
                status,
                rules.scoringMode().name(),
                rules.goatThreshold(),
                rules.lowerScoreIsBetter(),
                room.matchOver(),
                room.goatIds(),
                playerViews,
                yourHand,
                chain,
                actions,
                roundView,
                revealedHands
        );
    }

    private int safeHandSize(GameState game, String playerId) {
        for (PlayerState ps : game.players()) {
            if (ps.id().equals(playerId)) {
                return ps.hand().size();
            }
        }
        return 0;
    }

    private String buildRoundSummary(GameRoom room, RoundResult res) {
        String winners = res.winnerIds().stream()
                .map(id -> room.find(id).map(Player::nickname).orElse("Player"))
                .collect(Collectors.joining(", "));
        String base;
        if (res.reason() == RoundEndReason.EMPTY_HAND) {
            base = winners + " went out with an empty hand!";
        } else if (res.tie()) {
            int pips = res.winnerIds().isEmpty() ? 0 : res.remainingPips().getOrDefault(res.winnerIds().get(0), 0);
            base = "Game blocked! Tie between " + winners + " (" + pips + " pips each).";
        } else {
            int pips = res.winnerIds().isEmpty() ? 0 : res.remainingPips().getOrDefault(res.winnerIds().get(0), 0);
            base = "Game blocked! " + winners + " wins with " + pips + " pips.";
        }
        if (room.matchOver()) {
            if (!room.goatIds().isEmpty()) {
                String goats = room.goatIds().stream()
                        .map(id -> room.find(id).map(Player::nickname).orElse("Player"))
                        .collect(Collectors.joining(", "));
                return base + " Match over — Kozel (Goat): " + goats + "!";
            }
            return base + " Match over!";
        }
        return base;
    }

    private String buildStatus(
            GameRoom room,
            GameState game,
            Player viewer,
            boolean yourTurn,
            boolean turnPaused,
            RoundView roundView
    ) {
        if (game == null) {
            int count = room.players().size();
            if (count < MIN_PLAYERS) {
                return "Waiting for players (" + count + "/" + room.maxPlayers() + ")...";
            }
            if (room.players().stream().anyMatch(p -> !p.bot() && !p.connected())) {
                return "Waiting for disconnected player to return...";
            }
            return viewer.host() ? "Ready! Press Start Game when everyone is in." : "Waiting for host to start the game...";
        }
        if (game.phase() == GamePhase.FINISHED && roundView != null) {
            return roundView.summary();
        }
        String currentName = room.find(game.currentPlayerId()).map(Player::nickname).orElse("Player");
        if (turnPaused) {
            return "Paused — waiting for " + currentName + " to reconnect";
        }
        if (!game.chainOpen()) {
            if (yourTurn) {
                if (gameEngine.rules().mustPlayOpeningTile() && game.openingTileId() >= 0) {
                    DominoTile open = TileSet.standard().get(game.openingTileId());
                    return "Your turn — play the opening tile (" + open.a() + "-" + open.b() + ")";
                }
                return "Your turn — play any tile to open";
            }
            return currentName + " opens the round";
        }
        if (yourTurn) {
            List<LegalMove> moves = gameEngine.legalMoves(game, viewer.id());
            if (moves.isEmpty()) {
                return game.boneyardCount() > 0
                        ? "No matching tile — draw from the boneyard"
                        : "No matching tile and boneyard is empty — pass turn";
            }
            return "Your turn";
        }
        return currentName + "'s turn";
    }
}