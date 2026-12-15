package com.ai.rl.training;

import java.util.Random;

public final class ReplayBuffer {

    private final int capacity;
    private final float[][] states;
    private final float[] targets;
    private int writeIndex;
    private int size;

    public ReplayBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
        this.states = new float[capacity][];
        this.targets = new float[capacity];
    }

    public void add(float[] state, float target) {
        states[writeIndex] = state;
        targets[writeIndex] = target;
        writeIndex = (writeIndex + 1) % capacity;
        if (size < capacity) {
            size++;
        }
    }

    public int size() {
        return size;
    }

    public void sampleBatch(int batchSize, Random random, float[][] batchStates, float[] batchTargets) {
        if (size < batchSize) {
            throw new IllegalStateException("Not enough samples in ReplayBuffer: " + size);
        }
        for (int i = 0; i < batchSize; i++) {
            int idx = random.nextInt(size);
            batchStates[i] = states[idx];
            batchTargets[i] = targets[idx];
        }
    }
}