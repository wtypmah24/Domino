package com.ai.bot;

import com.ai.rl.encoding.RoundTracker;
import com.ai.rl.encoding.StateEncoder;
import com.ai.rl.nn.SimpleMlp;
import com.domino.game.GameEngine;
import com.domino.game.GameState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MultiModeNnBot implements DominoBot {

    private static final Logger LOG = Logger.getLogger(MultiModeNnBot.class.getName());
    private static final List<Integer> SUPPORTED_PLAYER_COUNTS = Collections.unmodifiableList(Arrays.asList(2, 3, 4));

    private final Map<Integer, NnBot> botsByPlayerCount;

    public MultiModeNnBot(GameEngine engine, Path modelsDir) throws IOException {
        this(engine, modelsDir, new RoundTracker(), Collections.<String, Integer>emptyMap());
    }

    public MultiModeNnBot(
            GameEngine engine,
            Path modelsDir,
            RoundTracker tracker,
            Map<String, Integer> matchScores
    ) throws IOException {
        Random evalRandom = new Random();
        Map<Integer, NnBot> map = new HashMap<>();
        map.put(2, loadBot(engine, 2, modelsDir.resolve("domino-nn-2p-best.bin"), evalRandom, tracker, matchScores));
        map.put(3, loadBot(engine, 3, modelsDir.resolve("domino-nn-3p-best.bin"), evalRandom, tracker, matchScores));
        map.put(4, loadBot(engine, 4, modelsDir.resolve("domino-nn-4p-best.bin"), evalRandom, tracker, matchScores));
        this.botsByPlayerCount = Collections.unmodifiableMap(map);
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
        this.botsByPlayerCount = Collections.unmodifiableMap(bots);
    }

    public static Path resolveDefaultModelsDir() {
        List<Path> candidates = Arrays.asList(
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
            return Collections.emptyMap();
        }
        Path normalizedDir = modelsDir.toAbsolutePath().normalize();
        for (int playerCount : SUPPORTED_PLAYER_COUNTS) {
            Path file = normalizedDir.resolve("domino-nn-" + playerCount + "p-best.bin");
            if (!Files.isRegularFile(file)) {
                LOG.log(Level.WARNING, "NN model file not found for {0} players at {1}", new Object[]{playerCount, file});
                continue;
            }
            try {
                loaded.put(playerCount, SimpleMlp.load(file));
                LOG.log(Level.INFO, "Loaded NN model for {0} players from {1}", new Object[]{playerCount, file});
            } catch (IOException ex) {
                LOG.log(Level.WARNING, "Failed to load NN model for {0} players from {1}: {2}",
                        new Object[]{playerCount, file, ex.getMessage()});
            }
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(loaded));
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
