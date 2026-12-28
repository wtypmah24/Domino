package com.ai.rl.training;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Arrays;

public final class TransitionStep {

    private final float[] features;
    private final float greedyValue;

    @JsonCreator
    public TransitionStep(
            @JsonProperty("features") float[] features,
            @JsonProperty("greedyValue") float greedyValue
    ) {
        this.features = features;
        this.greedyValue = greedyValue;
    }

    public float[] getFeatures() {
        return features;
    }

    public float getGreedyValue() {
        return greedyValue;
    }

    public float[] features() {
        return features;
    }

    public float greedyValue() {
        return greedyValue;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TransitionStep that)) return false;
        return Float.compare(that.greedyValue, greedyValue) == 0
                && Arrays.equals(features, that.features);
    }

    @Override
    public int hashCode() {
        int result = Float.hashCode(greedyValue);
        result = 31 * result + Arrays.hashCode(features);
        return result;
    }
}
