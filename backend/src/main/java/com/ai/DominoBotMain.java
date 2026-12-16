package com.ai;

import com.ai.bot.BotFactory;
import com.ai.bot.DominoBot;
import com.ai.rl.encoding.RoundTracker;
import com.ai.simulation.GameSimulator;
import com.ai.simulation.TournamentRunner;
import com.domino.config.DominoConfig;
import com.domino.config.DominoProperties;
import com.domino.game.GameEngine;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

@SpringBootConfiguration
@EnableAutoConfiguration
@Import(DominoConfig.class)
@EnableConfigurationProperties(DominoProperties.class)
public class DominoBotMain {

    private static final int TOTAL_SETS = 10_000;
    private static final int TARGET_SCORE = 101;

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(DominoBotMain.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);
    }

    @Bean
    public CommandLineRunner runBots(GameEngine engine, Random dominoRandom) {
        return args -> {
            RoundTracker tracker = new RoundTracker();
            Map<String, Integer> matchScores = new LinkedHashMap<>();
            Map<String, DominoBot> bots = BotFactory.createDefaultBots(
                    engine,
                    dominoRandom,
                    tracker,
                    matchScores
            );
            GameSimulator simulator = new GameSimulator(engine);
            TournamentRunner runner = new TournamentRunner(simulator, dominoRandom);

            Map<String, Integer> results = runner.run(bots, TOTAL_SETS, TARGET_SCORE);
            runner.printResults(results, TOTAL_SETS);
        };
    }
}