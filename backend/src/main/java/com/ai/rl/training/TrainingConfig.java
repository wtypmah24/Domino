package com.ai.rl.training;

import java.nio.file.Path;

public record TrainingConfig(
        int playerCount,
        int phase1Rounds,
        int phase2Rounds,
        float phase1EpsilonStart,
        float phase1EpsilonEnd,
        float phase2Epsilon,
        float selfPlayCurrentProb,
        float selfPlayPoolProb,
        int checkpointIntervalRounds,
        int maxCheckpointPoolSize,
        int replayBufferCapacity,
        float lambda,
        float gamma,
        int batchSize,
        float learningRate,
        int trainEveryGames,
        int gradStepsPerTrain,
        int benchmarkEveryRounds,
        int benchmarkSets,
        Path bestModelPath,
        Path finalModelPath
) {

    public static TrainingConfig forPlayers(int playerCount) {
        if (playerCount < 2 || playerCount > 4) {
            throw new IllegalArgumentException("playerCount must be in 2..4");
        }

        int phase1Rounds = (playerCount == 4) ? 45_000 : 35_000;
        int phase2Rounds = (playerCount == 4) ? 135_000 : 105_000;
        float lambda = switch (playerCount) {
            case 2 -> 0.75f;
            case 3 -> 0.70f;
            default -> 0.65f;
        };

        return new TrainingConfig(
                playerCount,
                phase1Rounds,
                phase2Rounds,
                0.30f,
                0.05f,
                0.04f,
                0.60f,
                0.30f,
                4_500,
                25,
                45_000,
                lambda,     // 0.75 (2P) / 0.70 (3P) / 0.65 (4P)
                1.0f,
                128,
                0.0003f,
                8,
                2,
                5_000,
                2_000,
                Path.of("models/domino-nn-" + playerCount + "p-best.bin"),
                Path.of("models/domino-nn-" + playerCount + "p-final.bin")
        );
    }

    public static TrainingConfig defaultConfig() {
        return forPlayers(4);
    }
}