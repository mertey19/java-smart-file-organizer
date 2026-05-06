package com.mert.sfo.service;

import com.mert.sfo.model.HistoryPayload;
import com.mert.sfo.model.OperationRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class HistoryService {
    private final Path path;
    private HistoryPayload payload = new HistoryPayload();

    public HistoryService(Path path) {
        this.path = path;
        load();
    }

    public void load() {
        try {
            if (!Files.exists(path)) {
                payload = new HistoryPayload();
                return;
            }
            payload = JsonStore.MAPPER.readValue(path.toFile(), HistoryPayload.class);
        } catch (IOException e) {
            payload = new HistoryPayload();
        }
    }

    public void save() {
        try {
            Files.createDirectories(path.getParent());
            JsonStore.MAPPER.writeValue(path.toFile(), payload);
        } catch (IOException ignored) {
        }
    }

    public void push(OperationRecord op) {
        payload.operations.add(op);
        save();
    }

    public OperationRecord peekLast() {
        if (payload.operations.isEmpty()) return null;
        return payload.operations.get(payload.operations.size() - 1);
    }

    public void popLast() {
        if (!payload.operations.isEmpty()) {
            payload.operations.remove(payload.operations.size() - 1);
            save();
        }
    }
}
