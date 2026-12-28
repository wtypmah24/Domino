package com.domino.config;

import com.domino.game.GameEngine;
import com.domino.game.ScoringService;
import com.domino.room.RoomCodeGenerator;
import com.domino.room.RoomCodes;
import com.domino.room.RoomManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Random;

@Configuration
public class DominoConfig {

    @Bean
    public Clock dominoClock() {
        return Clock.systemUTC();
    }

    @Bean
    public Random dominoRandom() {
        return new SecureRandom();
    }

    @Bean
    public RoomCodes roomCodes() {
        return new RoomCodeGenerator();
    }

    @Bean
    public RoomManager roomManager(RoomCodes roomCodes, DominoProperties properties) {
        return new RoomManager(roomCodes, properties.getMaxRooms());
    }

    @Bean
    public ScoringService scoringService() {
        return new ScoringService();
    }

    @Bean
    public GameEngine gameEngine(DominoProperties properties, ScoringService scoringService) {
        return new GameEngine(properties.toRules(), scoringService);
    }

    @Bean
    public ObjectMapper objectMapper() {
        return GameEngine.createObjectMapper();
    }
}
