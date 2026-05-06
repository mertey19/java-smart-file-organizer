package com.mert.sfo;

import com.mert.sfo.model.AppConfig;
import com.mert.sfo.service.HistoryService;
import com.mert.sfo.service.OrganizerService;
import com.mert.sfo.service.RuleEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryUndoTest {
    @TempDir
    Path tmp;

    @Test
    void undoRoundtrip() throws Exception {
        Path data = tmp.resolve("data");
        HistoryService history = new HistoryService(data.resolve("history.json"));
        OrganizerService svc = new OrganizerService();
        AppConfig cfg = new AppConfig();

        Path source = tmp.resolve("doc.txt");
        Files.writeString(source, "a");
        var plan = svc.plan(tmp, new RuleEngine(Map.of()), cfg);
        svc.execute(tmp, plan, cfg, history, s -> {});
        assertTrue(Files.exists(tmp.resolve("Documents").resolve("doc.txt")));
        svc.undoLast(history, s -> {});
        assertTrue(Files.exists(source));
    }
}
