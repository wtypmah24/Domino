package com.ai.rl.training;

import com.ai.rl.nn.SimpleMlp;

import java.util.List;
import java.util.Random;

public final class TdTrainer {

    private final SimpleMlp network;
    private final ReplayBuffer replayBuffer;
    private final Random random;

    private final float lambda;
    private final float gamma;
    private final int batchSize;
    private final float learningRate;
    private final int trainEveryGames;
    private final int gradStepsPerTrain;

    private final float[][] batchStates;
    private final float[] batchTargets;

    private int gamesSeen;
    private double lossWindowSum;
    private int lossWindowCount;

    public TdTrainer(
            SimpleMlp network,
            ReplayBuffer replayBuffer,
            Random random,
            float lambda,
            float gamma,
            int batchSize,
            float learningRate,
            int trainEveryGames,
            int gradStepsPerTrain
    ) {
        this.network = network;
        this.replayBuffer = replayBuffer;
        this.random = random;
        this.lambda = lambda;
        this.gamma = gamma;
        this.batchSize = batchSize;
        this.learningRate = learningRate;
        this.trainEveryGames = trainEveryGames;
        this.gradStepsPerTrain = gradStepsPerTrain;
        this.batchStates = new float[batchSize][];
        this.batchTargets = new float[batchSize];
    }

    public void onRoundFinished(List<TransitionStep> trajectory, float terminalReward) {
        int steps = trajectory.size();
        if (steps > 0) {
            // TD(λ) backward pass from the round's terminal reward
            float target = terminalReward;
            replayBuffer.add(trajectory.get(steps - 1).features(), target);

            for (int t = steps - 2; t >= 0; t--) {
                float nextGreedyValue = trajectory.get(t + 1).greedyValue();
                target = (1.0f - lambda) * gamma * nextGreedyValue + lambda * gamma * target;
                replayBuffer.add(trajectory.get(t).features(), target);
            }
        }

        gamesSeen++;
        if (gamesSeen % trainEveryGames == 0 && replayBuffer.size() >= batchSize) {
            for (int step = 0; step < gradStepsPerTrain; step++) {
                replayBuffer.sampleBatch(batchSize, random, batchStates, batchTargets);
                float loss = network.trainBatch(batchStates, batchTargets, batchSize, learningRate);
                lossWindowSum += loss;
                lossWindowCount++;
            }
        }
    }

    public float consumeAverageLoss() {
        if (lossWindowCount == 0) {
            return 0.0f;
        }
        float avg = (float) (lossWindowSum / lossWindowCount);
        lossWindowSum = 0.0;
        lossWindowCount = 0;
        return avg;
    }

    public int bufferSize() {
        return replayBuffer.size();
    }
}