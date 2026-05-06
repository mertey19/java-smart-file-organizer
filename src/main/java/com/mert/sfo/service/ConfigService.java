package com.mert.sfo.service;

import com.mert.sfo.model.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigService {
    private final Path path;

    public ConfigService(Path path) {
        this.path = path;
    }

    public AppConfig load() {
        try {
            if (!Files.exists(path)) return new AppConfig();
            return JsonStore.MAPPER.readValue(path.toFile(), AppConfig.class);
        } catch (IOException e) {
            return new AppConfig();
        }
    }

    public void save(AppConfig config) {
        try {
            Files.createDirectories(path.getParent());
            JsonStore.MAPPER.writeValue(path.toFile(), config);
        } catch (IOException ignored) {
        }
    }
}
