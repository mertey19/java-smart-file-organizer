package com.mert.sfo.service;

import com.mert.sfo.model.AppConfig;
import com.mert.sfo.model.MoveEntry;
import com.mert.sfo.model.OperationRecord;
import com.mert.sfo.model.PreviewItem;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Consumer;

public class OrganizerService {
    private static final Set<String> SYSTEM_SKIP = Set.of("desktop.ini", "thumbs.db", ".ds_store");

    public List<Path> scanFiles(Path root, RuleEngine rules, AppConfig cfg) throws IOException {
        List<Path> out = new ArrayList<>();
        if (!cfg.includeSubfolders) {
            try (var stream = Files.list(root)) {
                stream.filter(Files::isRegularFile).forEach(p -> { if (isValidFile(p, cfg)) out.add(p); });
            }
            return out;
        }
        Set<String> skip = rules.allCategoryNames();
        try (var walk = Files.walk(root)) {
            walk.forEach(p -> {
                if (!Files.isRegularFile(p)) return;
                Path rel = root.relativize(p);
                if (rel.getNameCount() > 1 && skip.contains(rel.getName(0).toString())) return;
                if (isValidFile(p, cfg)) out.add(p);
            });
        }
        return out;
    }

    public List<PreviewItem> plan(Path root, RuleEngine rules, AppConfig cfg) throws IOException {
        List<PreviewItem> plan = new ArrayList<>();
        for (Path p : scanFiles(root, rules, cfg)) {
            String cat = rules.categoryFor(p);
            Path target = uniqueTarget(root.resolve(cat), p.getFileName().toString());
            plan.add(new PreviewItem(p, cat, target));
        }
        return plan;
    }

    public List<String> execute(Path root, List<PreviewItem> plan, AppConfig cfg, HistoryService history, Consumer<String> log) {
        List<String> errors = new ArrayList<>();
        List<MoveEntry> moved = new ArrayList<>();
        Map<String, Integer> perCat = new HashMap<>();
        for (PreviewItem item : plan) {
            try {
                if (!Files.isRegularFile(item.source)) continue;
                Path dest = uniqueTarget(root.resolve(item.category), item.source.getFileName().toString());
                if (cfg.createCategoryFolders) Files.createDirectories(dest.getParent());
                else if (!Files.exists(dest.getParent())) {
                    errors.add("Target folder missing: " + dest.getParent());
                    continue;
                }
                Files.move(item.source, dest);
                moved.add(new MoveEntry(item.source.toString(), dest.toString()));
                perCat.merge(item.category, 1, Integer::sum);
                log.accept("Moved " + item.source.getFileName() + " -> " + item.category + "/");
            } catch (IOException e) {
                errors.add(e.getMessage());
            }
        }
        if (!moved.isEmpty()) {
            OperationRecord op = new OperationRecord();
            op.id = UUID.randomUUID().toString();
            op.timestamp = Instant.now().toString();
            op.rootFolder = root.toString();
            op.moves = moved;
            history.push(op);
            cfg.totalOrganized += moved.size();
            cfg.lastOrganizedIso = Instant.now().toString();
            perCat.forEach((k, v) -> cfg.statsFilesPerCategory.merge(k, v, Integer::sum));
        }
        return errors;
    }

    public String undoLast(HistoryService history, Consumer<String> log) {
        OperationRecord op = history.peekLast();
        if (op == null) return "No operation to undo.";

        List<String> failures = new ArrayList<>();
        List<MoveEntry> rev = new ArrayList<>(op.moves);
        Collections.reverse(rev);
        for (MoveEntry m : rev) {
            Path src = Paths.get(m.destination);
            Path dst = Paths.get(m.source);
            try {
                if (!Files.isRegularFile(src)) {
                    failures.add("Missing target: " + src);
                    continue;
                }
                if (!Files.exists(dst.getParent())) {
                    failures.add("Original folder missing: " + dst.getParent());
                    continue;
                }
                if (Files.exists(dst)) dst = uniqueTarget(dst.getParent(), dst.getFileName().toString());
                Files.move(src, dst);
            } catch (IOException e) {
                failures.add(e.getMessage());
            }
        }
        if (!failures.isEmpty()) return "Undo warnings:\n" + String.join("\n", failures);
        history.popLast();
        log.accept("Undo completed.");
        return "Undo completed.";
    }

    public boolean organizeSingle(Path root, Path file, RuleEngine rules, AppConfig cfg, HistoryService history, Consumer<String> log) {
        try {
            if (!Files.isRegularFile(file) || !isValidFile(file, cfg)) return false;
            Path rel = root.relativize(file);
            if (rel.getNameCount() > 1 && rules.allCategoryNames().contains(rel.getName(0).toString())) return false;
            String cat = rules.categoryFor(file);
            Path dest = uniqueTarget(root.resolve(cat), file.getFileName().toString());
            Files.createDirectories(dest.getParent());
            Files.move(file, dest);
            OperationRecord op = new OperationRecord();
            op.id = UUID.randomUUID().toString();
            op.timestamp = Instant.now().toString();
            op.rootFolder = root.toString();
            op.moves = List.of(new MoveEntry(file.toString(), dest.toString()));
            history.push(op);
            log.accept("Auto-organized " + file.getFileName() + " -> " + cat + "/");
            return true;
        } catch (Exception e) {
            log.accept("Auto-organize error: " + e.getMessage());
            return false;
        }
    }

    public static Path uniqueTarget(Path dir, String filename) {
        Path candidate = dir.resolve(filename);
        if (!Files.exists(candidate)) return candidate;
        String stem = filename;
        String suffix = "";
        int i = filename.lastIndexOf('.');
        if (i >= 0) {
            stem = filename.substring(0, i);
            suffix = filename.substring(i);
        }
        int n = 1;
        while (true) {
            Path p = dir.resolve(stem + " (" + n + ")" + suffix);
            if (!Files.exists(p)) return p;
            n++;
        }
    }

    private boolean isValidFile(Path p, AppConfig cfg) {
        String n = p.getFileName().toString().toLowerCase();
        if (SYSTEM_SKIP.contains(n)) return false;
        if (cfg.ignoreHidden) {
            try {
                if (Files.isHidden(p)) return false;
            } catch (IOException ignored) {}
        }
        return true;
    }
}
