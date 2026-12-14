package com.ai;

import com.ai.bot.RandomBot;
import com.ai.simulation.GameSimulator;
import com.domino.config.DominoConfig;
import com.domino.config.DominoProperties;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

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
            String player1 = "bot1";
            String player2 = "bot2";

            List<String> players = List.of(player1, player2);

            GameState state = engine.start(players, dominoRandom);

            RandomBot bot1 =
                    new RandomBot(engine, dominoRandom);

            RandomBot bot2 =
                    new RandomBot(engine, dominoRandom);

            Map<String, RandomBot> bots = Map.of(
                    player1, bot1,
                    player2, bot2
            );

            GameSimulator simulator = new GameSimulator(engine);

            simulator.playGame(state, bots);
        };
    }
}