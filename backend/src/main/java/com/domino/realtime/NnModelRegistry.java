package com.domino.realtime;

import com.ai.rl.nn.SimpleMlp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class NnModelRegistry {

    private static final List<Integer> SUPPORTED_COUNTS = List.of(2, 3, 4);

    private final Map<Integer, SimpleMlp> models;

//    @Autowired
    public NnModelRegistry() {
        this(resolveDefaultModelsDir());
    }

    public NnModelRegistry(Path modelsDir) {
        Map<Integer, SimpleMlp> loaded = new LinkedHashMap<>();
        if (modelsDir != null) {
            for (int playerCount : SUPPORTED_COUNTS) {
                Path file = modelsDir.resolve("domino-nn-" + playerCount + "p-best.bin");
                if (!Files.isRegularFile(file)) {
                    log.warn("NN model file not found for {} players at {}", playerCount, file);
                    continue;
                }
                try {
                    loaded.put(playerCount, SimpleMlp.load(file));
                    log.info("Loaded NN model for {} players from {}", playerCount, file);
                } catch (IOException ex) {
                    log.warn("Failed to load NN model for {} players from {}: {}", playerCount, file, ex.getMessage());
                }
            }
        }
        this.models = Map.copyOf(loaded);
    }

    private static Path resolveDefaultModelsDir() {
        Path primary = Path.of("models");
        if (Files.isDirectory(primary)) {
            return primary;
        }
        Path parent = Path.of("../models");
        if (Files.isDirectory(parent)) {
            return parent;
        }
        return primary;
    }

    public Map<Integer, SimpleMlp> models() {
        return models;
    }

    public boolean supportsCapacity(int maxPlayers) {
        if (maxPlayers < 2 || maxPlayers > 4) {
            return false;
        }
        for (int count = 2; count <= maxPlayers; count++) {
            if (!models.containsKey(count)) {
                return false;
            }
        }
        return true;
    }
}
