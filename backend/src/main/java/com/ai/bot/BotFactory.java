package com.ai.bot;

import com.domino.game.GameEngine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class BotFactory {

    private BotFactory() {
    }

    public static Map<String, DominoBot> createDefaultBots(GameEngine engine, Random random) {
        Map<String, DominoBot> bots = new LinkedHashMap<>();
        // bots.put("RandomBot", new RandomBot(engine, random));
        bots.put("GreedyMin", new GreedyMinBot(engine));
        bots.put("GreedyMax", new GreedyMaxBot(engine));
        bots.put("GreedyHand", new GreedyHandBot(engine));
        bots.put("GreedyBoard", new GreedyBoardBot(engine));
        return bots;
    }
}