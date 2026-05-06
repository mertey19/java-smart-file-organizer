package com.mert.sfo.service;

import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class FolderMonitorService {
    private WatchService watchService;
    private ExecutorService executor;
    private volatile boolean running = false;

    public void start(Path root, Consumer<Path> onNewFile, Consumer<String> log) throws IOException {
        stop();
        watchService = FileSystems.getDefault().newWatchService();
        root.register(watchService, StandardWatchEventKinds.ENTRY_CREATE);
        running = true;
        executor = Executors.newSingleThreadExecutor();
        executor.submit(() -> {
            log.accept("Monitoring started: " + root);
            while (running) {
                WatchKey key;
                try { key = watchService.take(); } catch (InterruptedException e) { break; }
                for (WatchEvent<?> event : key.pollEvents()) {
                    if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE) {
                        Path p = root.resolve((Path) event.context());
                        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
                        if (Files.isRegularFile(p)) onNewFile.accept(p);
                    }
                }
                key.reset();
            }
        });
    }

    public void stop() {
        running = false;
        if (executor != null) executor.shutdownNow();
        if (watchService != null) {
            try { watchService.close(); } catch (IOException ignored) {}
        }
    }
}
