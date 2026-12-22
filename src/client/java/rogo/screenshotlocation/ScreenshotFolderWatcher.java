package rogo.screenshotlocation;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Locale;

/**
 * Plan B for clients like Dawn that save screenshots with their own code.
 *
 * Watches the normal screenshots folder in the background. When a new image
 * appears there, it waits until the other client has finished writing it,
 * then moves it to the player's folder (with subfolders if enabled).
 *
 * Works no matter how the screenshot was made - PNG or JPEG, any client.
 */
public final class ScreenshotFolderWatcher {
    private static final long CHECK_INTERVAL_MS = 250;
    private static final int MAX_ATTEMPTS = 40; // about 10 seconds
    private static Thread thread;

    private ScreenshotFolderWatcher() {
    }

    public static synchronized void start() {
        if (thread != null) return;
        thread = new Thread(ScreenshotFolderWatcher::run, "Screenshot Location folder watcher");
        thread.setDaemon(true); // never keeps the game from closing
        thread.start();
    }

    private static Path gameDir() {
        return FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
    }

    private static void run() {
        Path screenshotsDir = gameDir().resolve("screenshots");
        try {
            Files.createDirectories(screenshotsDir);
            try (WatchService watcher = screenshotsDir.getFileSystem().newWatchService()) {
                screenshotsDir.register(watcher, StandardWatchEventKinds.ENTRY_CREATE);
                ScreenshotLocationClient.LOGGER.info("Watching {} for screenshots saved by other clients", screenshotsDir);

                while (true) {
                    WatchKey key = watcher.take();
                    for (WatchEvent<?> event : key.pollEvents()) {
                        if (event.kind() == StandardWatchEventKinds.OVERFLOW) continue;
                        Path file = screenshotsDir.resolve((Path) event.context());
                        if (isImage(file)) {
                            moveWhenReady(file);
                        }
                    }
                    if (!key.reset()) break;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            ScreenshotLocationClient.LOGGER.warn("Screenshot folder watcher stopped", e);
        }
    }

    private static boolean isImage(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg");
    }

    private static void moveWhenReady(Path file) throws InterruptedException {
        long lastSize = -1;

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Thread.sleep(CHECK_INTERVAL_MS);

            if (!Files.exists(file)) return; // already gone (moved or deleted by someone else)

            File targetFolder = ScreenshotSaver.resolveDirectory(gameDir().toFile());
            if (targetFolder == null) return; // mod off, or vanilla folder is what the player wants

            Path targetDir = targetFolder.toPath().toAbsolutePath().normalize();
            if (targetDir.equals(file.toAbsolutePath().normalize().getParent())) return;

            // wait until the file stops growing, so we never move a half-written image
            long size;
            try {
                size = Files.size(file);
            } catch (IOException e) {
                continue;
            }
            if (size == 0 || size != lastSize) {
                lastSize = size;
                continue;
            }

            try {
                Files.createDirectories(targetDir);
                Path target = ScreenshotSaver.uniqueTarget(targetDir, file.getFileName().toString());
                Files.move(file, target);
                ScreenshotLocationClient.LOGGER.info("Moved screenshot {} -> {}", file, target);
                return;
            } catch (IOException e) {
                // probably still open in the other client - try again shortly
            }
        }
        ScreenshotLocationClient.LOGGER.warn("Gave up moving screenshot {} (file stayed locked)", file);
    }
}
