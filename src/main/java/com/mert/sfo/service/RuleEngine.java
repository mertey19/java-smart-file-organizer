package com.mert.sfo.service;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class RuleEngine {
    public static final Map<String, String> DEFAULT_RULES = new HashMap<>();
    static {
        put("Images", ".jpg", ".jpeg", ".png", ".gif", ".webp", ".svg", ".bmp");
        put("Videos", ".mp4", ".mkv", ".mov", ".avi", ".webm");
        put("Audio", ".mp3", ".wav", ".flac", ".m4a");
        put("PDFs", ".pdf");
        put("Documents", ".doc", ".docx", ".txt", ".rtf", ".md");
        put("Spreadsheets", ".xls", ".xlsx", ".csv");
        put("Presentations", ".ppt", ".pptx");
        put("Archives", ".zip", ".rar", ".7z", ".tar", ".gz");
        put("Code", ".py", ".java", ".js", ".ts", ".html", ".css", ".cpp", ".c", ".cs", ".json", ".xml", ".sql");
        put("Installers", ".exe", ".msi", ".dmg", ".apk");
    }

    private final Map<String, String> customRules;

    public RuleEngine(Map<String, String> customRules) {
        this.customRules = customRules;
    }

    public String categoryFor(Path path) {
        String ext = extension(path.getFileName().toString());
        if (customRules != null && customRules.containsKey(ext)) return customRules.get(ext);
        return DEFAULT_RULES.getOrDefault(ext, "Others");
    }

    public Set<String> allCategoryNames() {
        java.util.HashSet<String> set = new java.util.HashSet<>(DEFAULT_RULES.values());
        if (customRules != null) set.addAll(customRules.values());
        set.add("Others");
        return set;
    }

    public static String normalizeExt(String ext) {
        String normalizedExtension = ext.trim().toLowerCase();
        return normalizedExtension.startsWith(".") ? normalizedExtension : "." + normalizedExtension;
    }

    private static String extension(String name) {
        int i = name.lastIndexOf('.');
        if (i < 0) return "";
        return name.substring(i).toLowerCase();
    }

    private static void put(String category, String... exts) {
        for (String ext : exts) DEFAULT_RULES.put(ext, category);
    }
}
