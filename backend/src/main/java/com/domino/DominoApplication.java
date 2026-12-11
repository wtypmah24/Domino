package com.domino;

import com.domino.config.DominoProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(DominoProperties.class)
public class DominoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DominoApplication.class, args);
    }
}
