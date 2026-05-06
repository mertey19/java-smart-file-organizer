package com.mert.sfo.model;

import java.nio.file.Path;

public class PreviewItem {
    public final Path source;
    public final String category;
    public final Path target;

    public PreviewItem(Path source, String category, Path target) {
        this.source = source;
        this.category = category;
        this.target = target;
    }
}
