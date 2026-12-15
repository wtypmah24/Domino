package com.ai.rl.training;

import com.ai.bot.DominoBot;
import com.ai.bot.GreedyBoardBot;
import com.ai.bot.NnBot;
import com.ai.rl.encoding.RoundTracker;
import com.ai.rl.encoding.StateEncoder;
import com.ai.rl.nn.SimpleMlp;
import com.domino.game.GameEngine;
import com.domino.game.GamePhase;
import com.domino.game.GameRules;
import com.domino.game.GameState;
import com.domino.game.RoundResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class TrainingRunner {

    private static final String NN_PLAYER_ID = "NnBot";

    private final GameEngine engine;
    private final Random random;
    private final TrainingConfig config;

    public TrainingRunner(GameEngine engine, Random random, TrainingConfig config) {
        this.engine = engine;
        this.random = random;
        this.config = config;
    }

    public SimpleMlp train() throws IOException {
        StateEncoder encoder = new StateEncoder(config.playerCount());
        SimpleMlp network = new SimpleMlp(encoder.inputSize(), random);
        ReplayBuffer replayBuffer = new ReplayBuffer(config.replayBufferCapacity());
        TdTrainer trainer = new TdTrainer(
                network,
                replayBuffer,
                random,
                config.lambda(),
                config.gamma(),
                config.batchSize(),
                config.learningRate(),
                config.trainEveryGames(),
                config.gradStepsPerTrain()
        );

        DominoBot greedyBot = new GreedyBoardBot(engine);
        List<SimpleMlp> checkpointPool = new ArrayList<>();
        List<String> basePlayers = buildPlayerIds(config.playerCount());
        Map<String, Integer> matchScores = new LinkedHashMap<>();
        resetScores(basePlayers, matchScores);

        double bestSetWinRate = -1.0;

        System.out.printf("=== [%dP] Phase 1: Curriculum vs GreedyBoardBot ===%n", config.playerCount());
        bestSetWinRate = runPhase(
                "Phase 1",
                1,
                config.phase1Rounds(),
                encoder,
                network,
                trainer,
                greedyBot,
                checkpointPool,
                basePlayers,
                matchScores,
                bestSetWinRate,
                false
        );

        checkpointPool.add(network.copy());
        resetScores(basePlayers, matchScores);

        System.out.printf("=== [%dP] Phase 2: Self-Play (60%% current / 30%% pool / 10%% greedy) ===%n",
                config.playerCount());
        runPhase(
                "Phase 2",
                config.phase1Rounds() + 1,
                config.phase2Rounds(),
                encoder,
                network,
                trainer,
                greedyBot,
                checkpointPool,
                basePlayers,
                matchScores,
                bestSetWinRate,
                true
        );

        network.save(config.finalModelPath());
        System.out.println("Saved final model to: " + config.finalModelPath());
        return network;
    }

    private double runPhase(
            String phaseName,
            int startRoundOffset,
            int totalRounds,
            StateEncoder encoder,
            SimpleMlp network,
            TdTrainer trainer,
            DominoBot greedyBot,
            List<SimpleMlp> checkpointPool,
            List<String> basePlayers,
            Map<String, Integer> matchScores,
            double bestSetWinRate,
            boolean selfPlay
    ) throws IOException {
        RoundTracker tracker = new RoundTracker();
        List<TransitionStep> trajectory = new ArrayList<>();
        List<String> rotatedPlayers = new ArrayList<>(basePlayers);
        int targetScore = engine.rules().goatThreshold();

        for (int round = 0; round < totalRounds; round++) {
            float epsilon = selfPlay
                    ? config.phase2Epsilon()
                    : linearDecay(config.phase1EpsilonStart(), config.phase1EpsilonEnd(), round, totalRounds);

            Collections.rotate(rotatedPlayers, 1);

            trajectory.clear();
            tracker.reset(rotatedPlayers);

            NnBot learningBot = new NnBot(engine, encoder, network, random, tracker, matchScores, trajectory);
            learningBot.setEpsilon(epsilon);

            Map<String, DominoBot> bots = buildRoundBots(
                    rotatedPlayers,
                    learningBot,
                    encoder,
                    network,
                    checkpointPool,
                    greedyBot,
                    tracker,
                    matchScores,
                    selfPlay
            );

            GameState state = engine.start(rotatedPlayers, random);
            playTrackedRound(state, bots, tracker);

            RoundResult result = state.result();
            float reward = computeReward(result, NN_PLAYER_ID, engine.rules());
            trainer.onRoundFinished(trajectory, reward);

            result.penaltiesAwarded().forEach((player, pts) ->
                    matchScores.merge(player, pts, Integer::sum)
            );
            if (matchScores.values().stream().anyMatch(score -> score >= targetScore)) {
                resetScores(basePlayers, matchScores);
            }

            if (selfPlay && (round + 1) % config.checkpointIntervalRounds() == 0) {
                addCheckpoint(checkpointPool, network.copy());
            }

            int globalRound = startRoundOffset + round;
            if ((round + 1) % config.benchmarkEveryRounds() == 0) {
                BenchmarkStats stats = evaluateAgainstGreedy(encoder, network, greedyBot);
                float avgLoss = trainer.consumeAverageLoss();

                System.out.printf(
                        "[%dP | %s | Round %6d] eps=%.3f | loss=%.5f | buf=%6d | RoundWin=%.2f%% | SetWin=%.2f%%%n",
                        config.playerCount(),
                        phaseName,
                        globalRound,
                        epsilon,
                        avgLoss,
                        trainer.bufferSize(),
                        stats.roundWinRate(),
                        stats.setWinRate()
                );

                if (stats.setWinRate() > bestSetWinRate) {
                    bestSetWinRate = stats.setWinRate();
                    network.save(config.bestModelPath());
                    System.out.printf("  -> New best %dP model saved (SetWin=%.2f%%)%n",
                            config.playerCount(), bestSetWinRate);
                }
            }
        }
        return bestSetWinRate;
    }

    private Map<String, DominoBot> buildRoundBots(
            List<String> players,
            NnBot learningBot,
            StateEncoder encoder,
            SimpleMlp currentNetwork,
            List<SimpleMlp> checkpointPool,
            DominoBot greedyBot,
            RoundTracker tracker,
            Map<String, Integer> matchScores,
            boolean selfPlay
    ) {
        Map<String, DominoBot> bots = new HashMap<>();
        for (String playerId : players) {
            if (playerId.equals(NN_PLAYER_ID)) {
                bots.put(playerId, learningBot);
                continue;
            }
            if (!selfPlay) {
                bots.put(playerId, greedyBot);
                continue;
            }

            float roll = random.nextFloat();
            if (roll < config.selfPlayCurrentProb()) {
                NnBot opp = new NnBot(engine, encoder, currentNetwork, random, tracker, matchScores, null);
                opp.setEpsilon(config.phase2Epsilon());
                bots.put(playerId, opp);
            } else if (roll < config.selfPlayCurrentProb() + config.selfPlayPoolProb() && !checkpointPool.isEmpty()) {
                SimpleMlp snapshot = checkpointPool.get(random.nextInt(checkpointPool.size()));
                NnBot opp = new NnBot(engine, encoder, snapshot, random, tracker, matchScores, null);
                opp.setEpsilon(config.phase2Epsilon());
                bots.put(playerId, opp);
            } else {
                bots.put(playerId, greedyBot);
            }
        }
        return bots;
    }

    private void playTrackedRound(GameState state, Map<String, DominoBot> bots, RoundTracker tracker) {
        while (state.phase() == GamePhase.PLAYING) {
            String currentPlayerId = state.currentPlayerId();
            DominoBot bot = bots.get(currentPlayerId);
            if (bot == null) {
                throw new IllegalStateException("No bot found for player: " + currentPlayerId);
            }

            boolean wasOpen = state.chainOpen();
            int prevChainSize = state.chain().size();
            int prevLeft = state.leftEnd();
            int prevRight = state.rightEnd();

            bot.makeTurn(state, currentPlayerId);

            if (wasOpen && state.chain().size() == prevChainSize) {
                tracker.recordPass(currentPlayerId, prevLeft, prevRight);
            }
        }
    }

    private float computeReward(RoundResult result, String myId, GameRules rules) {
        Map<String, Integer> penalties = result.penaltiesAwarded();
        int myPoints = penalties.getOrDefault(myId, 0);

        int oppSum = 0;
        int oppCount = 0;
        for (Map.Entry<String, Integer> entry : penalties.entrySet()) {
            if (!entry.getKey().equals(myId)) {
                oppSum += entry.getValue();
                oppCount++;
            }
        }
        float oppAvgPoints = oppCount == 0 ? 0.0f : (float) oppSum / oppCount;

        return rules.lowerScoreIsBetter()
                ? (oppAvgPoints - myPoints) / 50.0f
                : (myPoints - oppAvgPoints) / 50.0f;
    }

    private BenchmarkStats evaluateAgainstGreedy(
            StateEncoder encoder,
            SimpleMlp network,
            DominoBot greedyBot
    ) {
        Random evalRandom = new Random(42L);
        List<String> players = new ArrayList<>(buildPlayerIds(config.playerCount()));
        RoundTracker tracker = new RoundTracker();
        int targetScore = engine.rules().goatThreshold();

        int totalSets = config.benchmarkSets();
        int setWins = 0;
        int totalRounds = 0;
        int roundWins = 0;

        for (int s = 0; s < totalSets; s++) {
            Collections.rotate(players, 1);
            Map<String, Integer> scores = new LinkedHashMap<>();
            resetScores(players, scores);

            NnBot evalNn = new NnBot(engine, encoder, network, evalRandom, tracker, scores, null);
            evalNn.setEpsilon(0.0f);

            Map<String, DominoBot> bots = new HashMap<>();
            for (String id : players) {
                bots.put(id, id.equals(NN_PLAYER_ID) ? evalNn : greedyBot);
            }

            while (scores.values().stream().noneMatch(score -> score >= targetScore)) {
                tracker.reset(players);
                GameState state = engine.start(players, evalRandom);
                playTrackedRound(state, bots, tracker);

                totalRounds++;
                RoundResult res = state.result();
                if (res.winnerIds().contains(NN_PLAYER_ID)) {
                    roundWins++;
                }
                res.penaltiesAwarded().forEach((player, pts) -> scores.merge(player, pts, Integer::sum));
            }

            if (scores.getOrDefault(NN_PLAYER_ID, 0) < targetScore) {
                setWins++;
            }
        }

        double roundWinRate = totalRounds == 0 ? 0.0 : roundWins * 100.0 / totalRounds;
        double setWinRate = setWins * 100.0 / totalSets;
        return new BenchmarkStats(roundWinRate, setWinRate);
    }

    private void addCheckpoint(List<SimpleMlp> pool, SimpleMlp snapshot) {
        if (pool.size() >= config.maxCheckpointPoolSize()) {
            pool.removeFirst();
        }
        pool.add(snapshot);
    }

    private static float linearDecay(float start, float end, int step, int totalSteps) {
        if (totalSteps <= 1) {
            return end;
        }
        float progress = Math.min(1.0f, (float) step / (totalSteps - 1));
        return start + (end - start) * progress;
    }

    private static List<String> buildPlayerIds(int playerCount) {
        List<String> ids = new ArrayList<>(playerCount);
        ids.add(NN_PLAYER_ID);
        for (int i = 1; i < playerCount; i++) {
            ids.add("Opp" + i);
        }
        return ids;
    }

    private static void resetScores(List<String> players, Map<String, Integer> scores) {
        scores.clear();
        for (String player : players) {
            scores.put(player, 0);
        }
    }

    private record BenchmarkStats(double roundWinRate, double setWinRate) {
    }
}