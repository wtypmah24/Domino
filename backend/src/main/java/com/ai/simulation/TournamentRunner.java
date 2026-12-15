package com.ai.simulation;

import com.ai.bot.DominoBot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TournamentRunner {

    private final GameSimulator simulator;
    private final Random random;

    public TournamentRunner(GameSimulator simulator, Random random) {
        this.simulator = simulator;
        this.random = random;
    }

    public Map<String, Integer> run(
            Map<String, DominoBot> bots,
            int totalSets,
            int targetScore
    ) {
        List<String> players = List.copyOf(bots.keySet());
        Map<String, Integer> setsLost = new LinkedHashMap<>();
        players.forEach(player -> setsLost.put(player, 0));

        for (int i = 0; i < totalSets; i++) {
            String setLoser = simulator.playSet(players, bots, random, targetScore);
            setsLost.merge(setLoser, 1, Integer::sum);
        }

        return setsLost;
    }

    public void printResults(Map<String, Integer> setsLost, int totalSets) {
        System.out.println("========== RESULTS ==========");
        System.out.println("Total sets: " + totalSets);

        setsLost.forEach((bot, count) -> {
            double lossRate = count * 100.0 / totalSets;
            System.out.printf("%s: %d sets lost (%.2f%%)%n", bot, count, lossRate);
        });
    }
}