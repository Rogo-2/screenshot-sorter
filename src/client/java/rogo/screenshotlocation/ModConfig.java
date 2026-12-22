package rogo.screenshotlocation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings, stored in .minecraft/config/screenshot-location.json
 */
public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("screenshot-location.json");
    private static ModConfig instance;

    /** Turn the whole mod on or off. */
    public boolean enabled = true;
    /** Custom screenshot folder. Empty = vanilla .minecraft/screenshots folder. */
    public String folder = "";
    /** Put screenshots in a subfolder named after the server or world. */
    public boolean perWorldSubfolders = false;

    public static ModConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static void load() {
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                instance = GSON.fromJson(reader, ModConfig.class);
            } catch (Exception e) {
                ScreenshotLocationClient.LOGGER.warn("Couldn't read config, using defaults", e);
            }
        }
        if (instance == null) instance = new ModConfig();
        if (instance.folder == null) instance.folder = "";
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(get(), writer);
            }
        } catch (IOException e) {
            ScreenshotLocationClient.LOGGER.warn("Couldn't save config", e);
        }
    }
}
