package com.mert.sfo;

import com.mert.sfo.model.AppConfig;
import com.mert.sfo.service.OrganizerService;
import com.mert.sfo.service.RuleEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OrganizerServiceTest {
    @TempDir
    Path tmp;

    @Test
    void uniqueTargetPath() throws Exception {
        Path dir = tmp.resolve("PDFs");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("a.pdf"), "x");
        Path p = OrganizerService.uniqueTarget(dir, "a.pdf");
        assertEquals("a (1).pdf", p.getFileName().toString());
    }

    @Test
    void planAndScan() throws Exception {
        Files.writeString(tmp.resolve("x.png"), "x");
        AppConfig cfg = new AppConfig();
        OrganizerService svc = new OrganizerService();
        var plan = svc.plan(tmp, new RuleEngine(Map.of()), cfg);
        assertFalse(plan.isEmpty());
        assertEquals("Images", plan.get(0).category);
    }
}
