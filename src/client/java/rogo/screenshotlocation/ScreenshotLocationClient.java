package rogo.screenshotlocation;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class ScreenshotLocationClient implements ClientModInitializer {
    public static final String MOD_ID = "screenshot-location";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        ScreenshotFolderWatcher.start();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                literal("screenshotlocation")
                        // /screenshotlocation  -> show current settings
                        .executes(ctx -> showStatus(ctx.getSource()))

                        // /screenshotlocation set <path>
                        .then(literal("set")
                                .then(argument("path", StringArgumentType.greedyString())
                                        .executes(ctx -> setFolder(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "path")))))

                        // /screenshotlocation reset  -> back to vanilla folder
                        .then(literal("reset")
                                .executes(ctx -> {
                                    ModConfig.get().folder = "";
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Component.literal("Screenshots go to the default folder again."));
                                    return 1;
                                }))

                        // /screenshotlocation subfolders <true|false>
                        .then(literal("subfolders")
                                .then(argument("enabled", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            boolean on = BoolArgumentType.getBool(ctx, "enabled");
                                            ModConfig.get().perWorldSubfolders = on;
                                            ModConfig.save();
                                            ctx.getSource().sendFeedback(Component.literal(
                                                    "Per-server/world subfolders: " + (on ? "ON" : "OFF")));
                                            return 1;
                                        })))

                        // /screenshotlocation toggle  -> turn the mod on/off
                        .then(literal("toggle")
                                .executes(ctx -> {
                                    ModConfig config = ModConfig.get();
                                    config.enabled = !config.enabled;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Component.literal(
                                            "Screenshot Location: " + (config.enabled ? "ON" : "OFF")));
                                    return 1;
                                }))

                        // /screenshotlocation open  -> clickable link to the folder
                        .then(literal("open")
                                .executes(ctx -> {
                                    File dir = currentFolder();
                                    dir.mkdirs();
                                    ctx.getSource().sendFeedback(folderLink(dir));
                                    return 1;
                                }))
        ));
    }

    private static int setFolder(FabricClientCommandSource source, String rawPath) {
        String path = rawPath.trim();
        // allow pasting paths copied from Explorer with quotes around them
        if (path.length() >= 2 && path.startsWith("\"") && path.endsWith("\"")) {
            path = path.substring(1, path.length() - 1);
        }

        File dir = new File(path);
        if (!dir.isAbsolute()) {
            source.sendError(Component.literal("Use a full path, like D:\\Pictures\\Minecraft"));
            return 0;
        }
        if (!dir.exists() && !dir.mkdirs()) {
            source.sendError(Component.literal("Couldn't create that folder."));
            return 0;
        }
        if (!dir.isDirectory() || !dir.canWrite()) {
            source.sendError(Component.literal("That isn't a folder Minecraft can write to."));
            return 0;
        }

        ModConfig.get().folder = dir.getAbsolutePath();
        ModConfig.save();
        source.sendFeedback(Component.literal("Screenshots will now be saved to: ").append(folderLink(dir)));
        return 1;
    }

    private static int showStatus(FabricClientCommandSource source) {
        ModConfig config = ModConfig.get();
        source.sendFeedback(Component.literal("Screenshot Location").withStyle(ChatFormatting.GOLD));
        source.sendFeedback(Component.literal("Enabled: " + (config.enabled ? "yes" : "no")));
        source.sendFeedback(Component.literal("Folder: ").append(folderLink(currentFolder())));
        source.sendFeedback(Component.literal("Per-server/world subfolders: " + (config.perWorldSubfolders ? "on" : "off")));
        source.sendFeedback(Component.literal("Commands: set <path>, reset, subfolders <true|false>, toggle, open")
                .withStyle(ChatFormatting.GRAY));
        return 1;
    }

    /** The base folder screenshots go to (without the per-world subfolder). */
    private static File currentFolder() {
        String folder = ModConfig.get().folder;
        return folder.isBlank()
                ? new File(Minecraft.getInstance().gameDirectory, "screenshots")
                : new File(folder);
    }

    private static Component folderLink(File dir) {
        File absolute = dir.getAbsoluteFile();
        return Component.literal(absolute.getPath())
                .withStyle(ChatFormatting.UNDERLINE)
                .withStyle(s -> s.withClickEvent(new ClickEvent.OpenFile(absolute)));
    }
}
