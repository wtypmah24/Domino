package com.ai.bot;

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

    public static Map<String, DominoBot> createDefaultBots(GameEngine engine, Random random) {
        Map<String, DominoBot> bots = new LinkedHashMap<>();
//        bots.put("RandomBot", new RandomBot(engine, random));
//        bots.put("GreedyMin", new GreedyMinBot(engine));
//        bots.put("GreedyMax", new GreedyMaxBot(engine));
//        bots.put("GreedyHand", new GreedyHandBot(engine));
        bots.put("GreedyBoard", new GreedyBoardBot(engine));
        bots.put("NnBot", createNnBot(engine));
        return bots;
    }

    public static DominoBot createNnBot(GameEngine engine) {
        try {
            return new MultiModeNnBot(engine, MODELS_DIR);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load NN models from " + MODELS_DIR, e);
        }
    }
}