package com.ai.bot;

import com.ai.rl.encoding.RoundTracker;
import com.domino.game.GameEngine;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class BotFactory {

    private static final Path MODELS_DIR = Path.of("models");

    private BotFactory() {
    }

    public static Map<String, DominoBot> createDefaultBots(
            GameEngine engine,
            Random random,
            RoundTracker tracker,
            Map<String, Integer> matchScores
    ) {
        Map<String, DominoBot> bots = new LinkedHashMap<>();
//        bots.put("GreedyMax", new GreedyMaxBot(engine));
//        bots.put("GreedyHand", new GreedyHandBot(engine));
        bots.put("GreedyBoard-1", new GreedyBoardBot(engine));
        bots.put("GreedyBoard-2", new GreedyBoardBot(engine));
        bots.put("GreedyBoard-3", new GreedyBoardBot(engine));
        bots.put("NnBot", createNnBot(engine, tracker, matchScores));
        return bots;
    }

    public static DominoBot createNnBot(
            GameEngine engine,
            RoundTracker tracker,
            Map<String, Integer> matchScores
    ) {
        try {
            return new MultiModeNnBot(engine, MODELS_DIR, tracker, matchScores);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load NN models from " + MODELS_DIR, e);
        }
    }
}