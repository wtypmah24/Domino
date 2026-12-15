package com.ai.bot;

import com.ai.rl.encoding.PlayerObservation;
import com.ai.rl.encoding.RoundTracker;
import com.ai.rl.encoding.StateEncoder;
import com.ai.rl.nn.SimpleMlp;
import com.ai.rl.training.TransitionStep;
import com.domino.game.GameEngine;
import com.domino.game.GameState;
import com.domino.game.LegalMove;

import java.util.List;
import java.util.Map;
import java.util.Random;

public class NnBot extends AbstractDominoBot {

    public enum ExplorationMode {
        EPSILON_GREEDY,
        SOFTMAX
    }

    private final StateEncoder encoder;
    private final SimpleMlp network;
    private final Random random;
    private final RoundTracker tracker;
    private final Map<String, Integer> matchScores;
    private final List<TransitionStep> trajectory;

    private ExplorationMode explorationMode = ExplorationMode.EPSILON_GREEDY;
    private float epsilon = 0.0f;
    private float softmaxTemperature = 0.25f;

    public NnBot(GameEngine engine, StateEncoder encoder, SimpleMlp network) {
        this(engine, encoder, network, new Random(), null, null, null);
    }

    public NnBot(
            GameEngine engine,
            StateEncoder encoder,
            SimpleMlp network,
            Random random,
            RoundTracker tracker,
            Map<String, Integer> matchScores,
            List<TransitionStep> trajectory
    ) {
        super(engine);
        this.encoder = encoder;
        this.network = network;
        this.random = random;
        this.tracker = tracker;
        this.matchScores = matchScores;
        this.trajectory = trajectory;
    }

    public void setEpsilon(float epsilon) {
        this.epsilon = epsilon;
    }

    public void setExplorationMode(ExplorationMode explorationMode) {
        this.explorationMode = explorationMode;
    }

    public void setSoftmaxTemperature(float softmaxTemperature) {
        this.softmaxTemperature = softmaxTemperature;
    }

    @Override
    protected LegalMove selectMove(GameState state, String playerId, List<LegalMove> moves) {
        PlayerObservation obs = PlayerObservation.from(state, playerId, tracker, matchScores);

        int count = moves.size();
        float[][] encoded = new float[count][];
        float[] values = new float[count];

        int bestIdx = 0;
        float bestValue = Float.NEGATIVE_INFINITY;

        for (int i = 0; i < count; i++) {
            encoded[i] = encoder.encode(obs, moves.get(i));
            values[i] = network.predict(encoded[i]);
            if (values[i] > bestValue) {
                bestValue = values[i];
                bestIdx = i;
            }
        }

        int chosenIdx = chooseIndex(values, bestIdx, bestValue);

        if (trajectory != null) {
            //store the features of the chosen move and the greedy state evaluation for TD(λ) bootstrapping.
            trajectory.add(new TransitionStep(encoded[chosenIdx], bestValue));
        }

        return moves.get(chosenIdx);
    }

    private int chooseIndex(float[] values, int bestIdx, float bestValue) {
        if (values.length <= 1 || epsilon <= 0.0f) {
            return bestIdx;
        }
        if (explorationMode == ExplorationMode.EPSILON_GREEDY) {
            return random.nextFloat() < epsilon ? random.nextInt(values.length) : bestIdx;
        }
        return sampleSoftmax(values, bestValue);
    }

    private int sampleSoftmax(float[] values, float maxVal) {
        float temp = Math.max(softmaxTemperature, 1e-4f);
        double[] probs = new double[values.length];
        double sum = 0.0;
        for (int i = 0; i < values.length; i++) {
            probs[i] = Math.exp((values[i] - maxVal) / temp);
            sum += probs[i];
        }
        double r = random.nextDouble() * sum;
        double cumulative = 0.0;
        for (int i = 0; i < probs.length; i++) {
            cumulative += probs[i];
            if (r <= cumulative) {
                return i;
            }
        }
        return values.length - 1;
    }
}