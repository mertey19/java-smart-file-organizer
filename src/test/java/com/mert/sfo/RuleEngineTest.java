package com.mert.sfo;

import com.mert.sfo.service.RuleEngine;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleEngineTest {
    @Test
    void defaultCategory() {
        RuleEngine engine = new RuleEngine(Map.of());
        assertEquals("Images", engine.categoryFor(Paths.get("a.png")));
        assertEquals("Others", engine.categoryFor(Paths.get("a.unknown")));
    }

    @Test
    void customCategory() {
        RuleEngine engine = new RuleEngine(Map.of(".psd", "Design"));
        assertEquals("Design", engine.categoryFor(Paths.get("a.psd")));
    }
}
