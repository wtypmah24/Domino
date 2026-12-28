package com.ai;

import com.ai.rl.training.TrainingConfig;
import com.ai.rl.training.TrainingRunner;
import com.domino.config.DominoConfig;
import com.domino.config.DominoProperties;
import com.domino.game.GameEngine;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Random;

@SpringBootConfiguration
@EnableAutoConfiguration
@Import(DominoConfig.class)
@EnableConfigurationProperties(DominoProperties.class)
public class DominoTrainMain {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(DominoTrainMain.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);
    }

    @Bean
    public CommandLineRunner trainBot(GameEngine engine, Random dominoRandom) {
        return args -> {
            for (int playerCount : List.of(2, 3, 4)) {
                System.out.println("\n==========================================");
                System.out.println("Training NN model for " + playerCount + " players");
                System.out.println("==========================================");

                TrainingConfig config = TrainingConfig.forPlayers(playerCount);
                TrainingRunner runner = new TrainingRunner(engine, dominoRandom, config);
                runner.train();
            }
        };
    }
}