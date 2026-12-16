package com.ai.bot;

import com.ai.rl.encoding.RoundTracker;
import com.ai.rl.encoding.StateEncoder;
import com.ai.rl.nn.SimpleMlp;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Slf4j
public final class MultiModeNnBot implements DominoBot {

    private static final List<Integer> SUPPORTED_PLAYER_COUNTS = List.of(2, 3, 4);

    private final Map<Integer, NnBot> botsByPlayerCount;

    public MultiModeNnBot(GameEngine engine, Path modelsDir) throws IOException {
        this(engine, modelsDir, new RoundTracker(), Map.of());
    }

    public MultiModeNnBot(
            GameEngine engine,
            Path modelsDir,
            RoundTracker tracker,
            Map<String, Integer> matchScores
    ) throws IOException {
        Random evalRandom = new Random();
        this.botsByPlayerCount = Map.of(
                2, loadBot(engine, 2, modelsDir.resolve("domino-nn-2p-best.bin"), evalRandom, tracker, matchScores),
                3, loadBot(engine, 3, modelsDir.resolve("domino-nn-3p-best.bin"), evalRandom, tracker, matchScores),
                4, loadBot(engine, 4, modelsDir.resolve("domino-nn-4p-best.bin"), evalRandom, tracker, matchScores)
        );
    }

    public MultiModeNnBot(
            GameEngine engine,
            Map<Integer, SimpleMlp> networksByPlayerCount,
            Random random,
            RoundTracker tracker,
            Map<String, Integer> matchScores
    ) {
        Map<Integer, NnBot> bots = new HashMap<>();
        for (Map.Entry<Integer, SimpleMlp> entry : networksByPlayerCount.entrySet()) {
            int playerCount = entry.getKey();
            bots.put(playerCount, new NnBot(
                    engine,
                    new StateEncoder(playerCount),
                    entry.getValue(),
                    random,
                    tracker,
                    matchScores,
                    null
            ));
        }
        this.botsByPlayerCount = Map.copyOf(bots);
    }

    public static Path resolveDefaultModelsDir() {
        List<Path> candidates = List.of(
                Path.of("models"),
                Path.of("backend", "models"),
                Path.of("..", "models")
        );
        for (Path dir : candidates) {
            if (hasAnyModelFile(dir)) {
                return dir;
            }
        }
        for (Path dir : candidates) {
            if (Files.isDirectory(dir)) {
                return dir;
            }
        }
        return Path.of("models");
    }

    public static Map<Integer, SimpleMlp> loadAvailableModels(Path modelsDir) {
        Map<Integer, SimpleMlp> loaded = new LinkedHashMap<>();
        if (modelsDir == null) {
            return Map.of();
        }
        Path normalizedDir = modelsDir.toAbsolutePath().normalize();
        for (int playerCount : SUPPORTED_PLAYER_COUNTS) {
            Path file = normalizedDir.resolve("domino-nn-" + playerCount + "p-best.bin");
            if (!Files.isRegularFile(file)) {
                log.warn("NN model file not found for {} players at {}", playerCount, file);
                continue;
            }
            try {
                loaded.put(playerCount, SimpleMlp.load(file));
                log.info("Loaded NN model for {} players from {}", playerCount, file);
            } catch (IOException ex) {
                log.warn("Failed to load NN model for {} players from {}: {}", playerCount, file, ex.getMessage());
            }
        }
        return Map.copyOf(loaded);
    }

    private static boolean hasAnyModelFile(Path dir) {
        if (!Files.isDirectory(dir)) {
            return false;
        }
        for (int playerCount : SUPPORTED_PLAYER_COUNTS) {
            if (Files.isRegularFile(dir.resolve("domino-nn-" + playerCount + "p-best.bin"))) {
                return true;
            }
        }
        return false;
    }

    private static NnBot loadBot(
            GameEngine engine,
            int playerCount,
            Path modelPath,
            Random random,
            RoundTracker tracker,
            Map<String, Integer> matchScores
    ) throws IOException {
        StateEncoder encoder = new StateEncoder(playerCount);
        SimpleMlp network = SimpleMlp.load(modelPath);
        return new NnBot(engine, encoder, network, random, tracker, matchScores, null);
    }

    @Override
    public void makeTurn(GameState state, String playerId) {
        int playerCount = state.players().size();
        NnBot bot = botsByPlayerCount.get(playerCount);
        if (bot == null) {
            throw new IllegalStateException("No NN model loaded for " + playerCount + " players");
        }
        bot.makeTurn(state, playerId);
    }
}