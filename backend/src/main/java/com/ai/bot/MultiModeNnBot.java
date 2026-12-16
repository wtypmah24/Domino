package com.ai.bot;

import com.ai.rl.encoding.RoundTracker;
import com.ai.rl.encoding.StateEncoder;
import com.ai.rl.nn.SimpleMlp;
import com.domino.game.GameEngine;
import com.domino.game.GameState;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;

public final class MultiModeNnBot implements DominoBot {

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