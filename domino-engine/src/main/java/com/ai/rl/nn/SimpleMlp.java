package com.ai.rl.nn;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

public final class SimpleMlp {

    private static final int MAGIC = 0x444D4C50; // "DMLP"
    private static final int FORMAT_VERSION = 1;

    private static final float LEAKY_ALPHA = 0.01f;
    private static final float ADAM_BETA1 = 0.9f;
    private static final float ADAM_BETA2 = 0.999f;
    private static final float ADAM_EPS = 1e-8f;
    private static final float DEFAULT_MAX_GRAD_NORM = 1.0f;

    private final int inputSize;
    private final Layer[] layers;
    private final float maxGradNorm;
    private long adamStep;

    private static final class Layer {
        final int in;
        final int out;
        final boolean linear;
        final float[] weights; // [out * in]
        final float[] biases;  // [out]

        // Adam Moments
        final float[] mW;
        final float[] vW;
        final float[] mB;
        final float[] vB;

        // Gradient accumulators for a mini-batch
        final float[] gradW;
        final float[] gradB;

        Layer(int in, int out, boolean linear, Random random) {
            this.in = in;
            this.out = out;
            this.linear = linear;
            this.weights = new float[out * in];
            this.biases = new float[out];
            this.mW = new float[out * in];
            this.vW = new float[out * in];
            this.mB = new float[out];
            this.vB = new float[out];
            this.gradW = new float[out * in];
            this.gradB = new float[out];

            if (random != null) {
                initWeights(random);
            }
        }

        private void initWeights(Random random) {
            // He initialization for LeakyReLU: sqrt(2 / ((1 + alpha^2) * fan_in))
            double std = linear
                    ? Math.sqrt(1.0 / in)
                    : Math.sqrt(2.0 / ((1.0 + LEAKY_ALPHA * LEAKY_ALPHA) * in));
            for (int i = 0; i < weights.length; i++) {
                weights[i] = (float) (random.nextGaussian() * std);
            }
        }

        void zeroGradients() {
            Arrays.fill(gradW, 0.0f);
            Arrays.fill(gradB, 0.0f);
        }

        Layer copy() {
            Layer clone = new Layer(in, out, linear, null);
            System.arraycopy(weights, 0, clone.weights, 0, weights.length);
            System.arraycopy(biases, 0, clone.biases, 0, biases.length);
            System.arraycopy(mW, 0, clone.mW, 0, mW.length);
            System.arraycopy(vW, 0, clone.vW, 0, vW.length);
            System.arraycopy(mB, 0, clone.mB, 0, mB.length);
            System.arraycopy(vB, 0, clone.vB, 0, vB.length);
            return clone;
        }
    }

    public SimpleMlp(int inputSize, Random random) {
        this(inputSize, DEFAULT_MAX_GRAD_NORM, random);
    }

    public SimpleMlp(int inputSize, float maxGradNorm, Random random) {
        this.inputSize = inputSize;
        this.maxGradNorm = maxGradNorm;
        this.layers = new Layer[]{
                new Layer(inputSize, 128, false, random),
                new Layer(128, 64, false, random),
                new Layer(64, 1, true, random)
        };
    }

    private SimpleMlp(int inputSize, float maxGradNorm, Layer[] layers, long adamStep) {
        this.inputSize = inputSize;
        this.maxGradNorm = maxGradNorm;
        this.layers = layers;
        this.adamStep = adamStep;
    }

    public int inputSize() {
        return inputSize;
    }

    public float predict(float[] input) {
        if (input.length != inputSize) {
            throw new IllegalArgumentException("Expected inputSize=" + inputSize + ", got=" + input.length);
        }
        float[] current = input;
        for (Layer layer : layers) {
            float[] next = new float[layer.out];
            for (int o = 0; o < layer.out; o++) {
                float sum = layer.biases[o];
                int rowOffset = o * layer.in;
                for (int i = 0; i < layer.in; i++) {
                    sum += layer.weights[rowOffset + i] * current[i];
                }
                if (!layer.linear && sum <= 0.0f) {
                    sum *= LEAKY_ALPHA;
                }
                next[o] = sum;
            }
            current = next;
        }
        return current[0];
    }

    public float trainBatch(float[][] inputs, float[] targets, int batchSize, float learningRate) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        for (Layer layer : layers) {
            layer.zeroGradients();
        }

        int numLayers = layers.length;
        float[][] preActs = new float[numLayers][];
        float[][] acts = new float[numLayers][];
        float[][] deltas = new float[numLayers][];
        for (int l = 0; l < numLayers; l++) {
            preActs[l] = new float[layers[l].out];
            acts[l] = new float[layers[l].out];
            deltas[l] = new float[layers[l].out];
        }

        float totalMse = 0.0f;
        float gradScale = 2.0f / batchSize;

        for (int b = 0; b < batchSize; b++) {
            float[] x = inputs[b];

            // Forward pass
            float[] prevAct = x;
            for (int l = 0; l < numLayers; l++) {
                Layer layer = layers[l];
                float[] z = preActs[l];
                float[] a = acts[l];

                for (int o = 0; o < layer.out; o++) {
                    float sum = layer.biases[o];
                    int rowOffset = o * layer.in;
                    for (int i = 0; i < layer.in; i++) {
                        sum += layer.weights[rowOffset + i] * prevAct[i];
                    }
                    z[o] = sum;
                    a[o] = (layer.linear || sum > 0.0f) ? sum : (sum * LEAKY_ALPHA);
                }
                prevAct = a;
            }

            float pred = acts[numLayers - 1][0];
            float err = pred - targets[b];
            totalMse += err * err;

            // Backward pass
            deltas[numLayers - 1][0] = gradScale * err;

            for (int l = numLayers - 1; l >= 0; l--) {
                Layer layer = layers[l];
                float[] delta = deltas[l];
                float[] actPrev = (l == 0) ? x : acts[l - 1];

                for (int o = 0; o < layer.out; o++) {
                    float d = delta[o];
                    layer.gradB[o] += d;
                    int rowOffset = o * layer.in;
                    for (int i = 0; i < layer.in; i++) {
                        layer.gradW[rowOffset + i] += d * actPrev[i];
                    }
                }

                if (l > 0) {
                    float[] prevDelta = deltas[l - 1];
                    Arrays.fill(prevDelta, 0.0f);
                    for (int o = 0; o < layer.out; o++) {
                        float d = delta[o];
                        int rowOffset = o * layer.in;
                        for (int i = 0; i < layer.in; i++) {
                            prevDelta[i] += layer.weights[rowOffset + i] * d;
                        }
                    }
                    float[] prevZ = preActs[l - 1];
                    for (int i = 0; i < prevDelta.length; i++) {
                        if (prevZ[i] <= 0.0f) {
                            prevDelta[i] *= LEAKY_ALPHA;
                        }
                    }
                }
            }
        }

        clipGradientsByGlobalNorm();
        applyAdam(learningRate);

        return totalMse / batchSize;
    }

    private void clipGradientsByGlobalNorm() {
        double normSq = 0.0;
        for (Layer layer : layers) {
            for (float g : layer.gradW) {
                normSq += (double) g * g;
            }
            for (float g : layer.gradB) {
                normSq += (double) g * g;
            }
        }
        double norm = Math.sqrt(normSq);
        if (norm > maxGradNorm && norm > 0.0) {
            float scale = (float) (maxGradNorm / norm);
            for (Layer layer : layers) {
                for (int i = 0; i < layer.gradW.length; i++) {
                    layer.gradW[i] *= scale;
                }
                for (int i = 0; i < layer.gradB.length; i++) {
                    layer.gradB[i] *= scale;
                }
            }
        }
    }

    private void applyAdam(float lr) {
        adamStep++;
        float bc1 = 1.0f - (float) Math.pow(ADAM_BETA1, adamStep);
        float bc2 = 1.0f - (float) Math.pow(ADAM_BETA2, adamStep);

        for (Layer layer : layers) {
            updateParamsAdam(layer.weights, layer.gradW, layer.mW, layer.vW, lr, bc1, bc2);
            updateParamsAdam(layer.biases, layer.gradB, layer.mB, layer.vB, lr, bc1, bc2);
        }
    }

    private static void updateParamsAdam(
            float[] params,
            float[] grads,
            float[] mArr,
            float[] vArr,
            float lr,
            float bc1,
            float bc2
    ) {
        for (int i = 0; i < params.length; i++) {
            float g = grads[i];
            float m = ADAM_BETA1 * mArr[i] + (1.0f - ADAM_BETA1) * g;
            float v = ADAM_BETA2 * vArr[i] + (1.0f - ADAM_BETA2) * g * g;
            mArr[i] = m;
            vArr[i] = v;

            float mHat = m / bc1;
            float vHat = v / bc2;
            params[i] -= lr * mHat / ((float) Math.sqrt(vHat) + ADAM_EPS);
        }
    }

    public SimpleMlp copy() {
        Layer[] cloned = new Layer[layers.length];
        for (int i = 0; i < layers.length; i++) {
            cloned[i] = layers[i].copy();
        }
        return new SimpleMlp(inputSize, maxGradNorm, cloned, adamStep);
    }

    public void save(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(path)))) {
            out.writeInt(MAGIC);
            out.writeInt(FORMAT_VERSION);
            out.writeInt(inputSize);
            out.writeFloat(maxGradNorm);
            out.writeLong(adamStep);
            out.writeInt(layers.length);

            for (Layer layer : layers) {
                out.writeInt(layer.in);
                out.writeInt(layer.out);
                out.writeBoolean(layer.linear);
                writeFloatArray(out, layer.weights);
                writeFloatArray(out, layer.biases);
                writeFloatArray(out, layer.mW);
                writeFloatArray(out, layer.vW);
                writeFloatArray(out, layer.mB);
                writeFloatArray(out, layer.vB);
            }
        }
    }

    public static SimpleMlp load(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return load(in);
        }
    }

    public static SimpleMlp load(InputStream inputStream) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(inputStream))) {
            int magic = in.readInt();
            if (magic != MAGIC) {
                throw new IOException("Invalid model file header");
            }
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IOException("Unsupported model format version: " + version);
            }

            int inputSize = in.readInt();
            float maxGradNorm = in.readFloat();
            long adamStep = in.readLong();
            int layerCount = in.readInt();

            Layer[] layers = new Layer[layerCount];
            for (int l = 0; l < layerCount; l++) {
                int fanIn = in.readInt();
                int fanOut = in.readInt();
                boolean linear = in.readBoolean();
                Layer layer = new Layer(fanIn, fanOut, linear, null);
                readFloatArray(in, layer.weights);
                readFloatArray(in, layer.biases);
                readFloatArray(in, layer.mW);
                readFloatArray(in, layer.vW);
                readFloatArray(in, layer.mB);
                readFloatArray(in, layer.vB);
                layers[l] = layer;
            }
            return new SimpleMlp(inputSize, maxGradNorm, layers, adamStep);
        }
    }

    private static void writeFloatArray(DataOutputStream out, float[] arr) throws IOException {
        for (float v : arr) {
            out.writeFloat(v);
        }
    }

    private static void readFloatArray(DataInputStream in, float[] arr) throws IOException {
        for (int i = 0; i < arr.length; i++) {
            arr[i] = in.readFloat();
        }
    }
}