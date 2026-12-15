package com.ai;

import com.ai.bot.*;
import com.ai.simulation.GameSimulator;
import com.domino.config.DominoConfig;
import com.domino.config.DominoProperties;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import com.domino.game.RoundResult;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@SpringBootApplication
@Import(DominoConfig.class)
@EnableConfigurationProperties(DominoProperties.class)
public class DominoBotMain {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(DominoBotMain.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);
    }

    @Bean
    public CommandLineRunner runBots(
            GameEngine engine,
            Random dominoRandom
    ) {
        return args -> {

            int totalSets = 100000;

            String player1 = "RandomBot";
            String player2 = "GreedyMin";
            String player3 = "GreedyMax";
            String player4 = "GreedyHand";
            String player5 = "GreedyBoard";

            List<String> players = List.of(
//                    player1,
                    player2,
                    player3,
                    player4,
                    player5
            );

            DominoBot greedyMax = new GreedyMaxBot(engine);
            DominoBot greedyMin = new GreedyMinBot(engine);
            DominoBot randomBot = new RandomBot(engine, dominoRandom);
            DominoBot greedyHand = new GreedyHandBot(engine);
            DominoBot greedyBoard = new GreedyBoardBot(engine);

            Map<String, DominoBot> bots = Map.of(
//                    player1, randomBot,
                    player2, greedyMin,
                    player3, greedyMax,
                    player4, greedyHand,
                    player5, greedyBoard
            );

            GameSimulator simulator = new GameSimulator(engine);

            Map<String, Integer> setWins = new HashMap<>();
//            setWins.put(player1, 0);
            setWins.put(player2, 0);
            setWins.put(player3, 0);
            setWins.put(player4, 0);
            setWins.put(player5, 0);

            for (int i = 0; i < totalSets; i++) {
                String setWinner = playSet(
                        engine,
                        simulator,
                        bots,
                        players,
                        dominoRandom
                );

                setWins.merge(setWinner, 1, Integer::sum);
            }

            System.out.println("========== RESULTS ==========");
            System.out.println("Total sets: " + totalSets);

            setWins.forEach((bot, count) -> {
                double winRate = count * 100.0 / totalSets;

                System.out.printf(
                        "%s: %d sets lost (%.2f%%)%n",
                        bot,
                        count,
                        winRate
                );
            });
        };
    }

    private String playSet(
            GameEngine engine,
            GameSimulator simulator,
            Map<String, DominoBot> bots,
            List<String> players,
            Random random
    ) {
        int targetScore = 100;

        Map<String, Integer> scores = new HashMap<>();
        players.forEach(player -> scores.put(player, 0));

        while (scores.values().stream().noneMatch(score -> score >= targetScore)) {
            GameState state = engine.start(players, random);
            simulator.playGame(state, bots);

            RoundResult result = state.result();

            result.penaltiesAwarded().forEach((player, points) ->
                    scores.merge(player, points, Integer::sum)
            );
        }

        return scores.entrySet().stream()
                .filter(entry -> entry.getValue() >= targetScore)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }
}
