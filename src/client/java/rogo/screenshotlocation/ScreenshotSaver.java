package rogo.screenshotlocation;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Works out where a screenshot should go and saves it there.
 */
public final class ScreenshotSaver {
    private ScreenshotSaver() {
    }

    /**
     * Returns the folder to save into, or null if vanilla behaviour is fine
     * (mod disabled, or no custom folder and no subfolders).
     */
    public static @Nullable File resolveDirectory(File workDir) {
        ModConfig config = ModConfig.get();
        if (!config.enabled) return null;
        if (config.folder.isBlank() && !config.perWorldSubfolders) return null;

        File dir = config.folder.isBlank()
                ? new File(workDir, "screenshots")
                : new File(config.folder);

        if (config.perWorldSubfolders) {
            String world = currentWorldName();
            if (world != null) dir = new File(dir, world);
        }
        return dir;
    }

    /** Server address in multiplayer, world name in singleplayer, null in menus. */
    public static @Nullable String currentWorldName() {
        Minecraft mc = Minecraft.getInstance();
        ServerData server = mc.getCurrentServer();
        if (server != null) return sanitize(server.ip);
        IntegratedServer local = mc.getSingleplayerServer();
        if (local != null) return sanitize(local.getWorldData().getLevelName());
        return null;
    }

    /** Removes characters Windows doesn't allow in folder names. */
    private static String sanitize(String name) {
        String clean = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (clean.isEmpty()) return "unknown";
        return clean.length() > 64 ? clean.substring(0, 64) : clean;
    }

    /** Saves the image on a background thread, same as vanilla. */
    public static void save(NativeImage image, File dir, Consumer<Component> callback) {
        dir.mkdirs();
        File file = uniqueFile(dir);
        Util.ioPool().execute(() -> {
            try (image) {
                image.writeToFile(file);
                Component name = Component.literal(file.getName())
                        .withStyle(ChatFormatting.UNDERLINE)
                        .withStyle(s -> s.withClickEvent(new ClickEvent.OpenFile(file.getAbsoluteFile())));
                callback.accept(Component.translatable("screenshot.success", name));
            } catch (Exception e) {
                ScreenshotLocationClient.LOGGER.warn("Couldn't save screenshot", e);
                callback.accept(Component.translatable("screenshot.failure", e.getMessage()));
            }
        });
    }

    /**
     * Safety net for clients (like Dawn) that take screenshots their own way.
     * Called whenever Minecraft writes ANY image file. If the file is headed for the
     * normal .minecraft/screenshots folder, we send it to the player's folder instead.
     * Anything else (other images, other folders) is left completely alone.
     */
    public static Path redirectIfScreenshot(Path file) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || file == null) return file;

            Path parent = file.toAbsolutePath().normalize().getParent();
            Path vanillaDir = mc.gameDirectory.toPath().toAbsolutePath().normalize().resolve("screenshots");
            if (parent == null || !parent.equals(vanillaDir)) return file;

            File dir = resolveDirectory(mc.gameDirectory);
            if (dir == null) return file;

            Path targetDir = dir.toPath().toAbsolutePath().normalize();
            if (targetDir.equals(parent)) return file;

            Files.createDirectories(targetDir);
            Path target = uniqueTarget(targetDir, file.getFileName().toString());

            ScreenshotLocationClient.LOGGER.info("Redirected screenshot {} -> {}", file, target);
            return target;
        } catch (Exception e) {
            ScreenshotLocationClient.LOGGER.warn("Couldn't redirect screenshot, saving to default folder", e);
            return file;
        }
    }

    /** A path in targetDir with this file name that doesn't exist yet: name.png -> name_2.png -> name_3.png */
    public static Path uniqueTarget(Path targetDir, String name) {
        Path target = targetDir.resolve(name);
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        int count = 2;
        while (Files.exists(target)) {
            target = targetDir.resolve(base + "_" + count + ext);
            count++;
        }
        return target;
    }

    /** Same naming as vanilla: 2026-12-21_19.25.00.png, then _2, _3... */
    private static File uniqueFile(File dir) {
        String name = Util.getFilenameFormattedDateTime();
        int count = 1;
        while (true) {
            File file = new File(dir, name + (count == 1 ? "" : "_" + count) + ".png");
            if (!file.exists()) return file;
            count++;
        }
    }
}
