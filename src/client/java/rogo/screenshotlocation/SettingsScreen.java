package rogo.screenshotlocation;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.Locale;

/**
 * The settings menu, opened from ModMenu.
 * Changes are only saved when you press Done.
 */
public class SettingsScreen extends Screen {
    private static final Component FOLDER_LABEL = Component.literal("Screenshot folder");
    private static final Component FOLDER_HINT = Component.literal("Empty = default (.minecraft/screenshots)");
    private static final Component ON = Component.literal("ON");
    private static final Component OFF = Component.literal("OFF");
    private static final int LABEL_COLOR = -6250336; // same grey vanilla uses for labels
    private static final int ERROR_COLOR = 0xFFFF5555;

    private final Screen lastScreen;
    private EditBox folderEdit;

    // values being edited, only written to the config on Done
    private boolean pendingEnabled;
    private boolean pendingSubfolders;
    private String pendingFolder;
    private @Nullable Component errorText;

    public SettingsScreen(Screen lastScreen) {
        super(Component.literal("Screenshot Location"));
        this.lastScreen = lastScreen;
        ModConfig config = ModConfig.get();
        this.pendingEnabled = config.enabled;
        this.pendingSubfolders = config.perWorldSubfolders;
        this.pendingFolder = config.folder;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;

        // folder text box
        this.folderEdit = new EditBox(this.font, left, 52, 300, 20, FOLDER_LABEL);
        this.folderEdit.setMaxLength(512);
        this.folderEdit.setValue(this.pendingFolder);
        this.folderEdit.setHint(FOLDER_HINT);
        this.folderEdit.setResponder(value -> {
            this.pendingFolder = value;
            this.errorText = null;
        });
        this.addWidget(this.folderEdit);

        // "Use default" and "Open folder"
        this.addRenderableWidget(Button.builder(Component.literal("Use default"), button -> {
            this.folderEdit.setValue("");
        }).bounds(left, 78, 147, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Open folder"), button -> openCurrentFolder())
                .bounds(left + 153, 78, 147, 20).build());

        // toggles
        this.addRenderableWidget(CycleButton.builder((Boolean value) -> value ? ON : OFF, this.pendingEnabled)
                .withValues(true, false)
                .create(left, 112, 300, 20, Component.literal("Mod enabled"),
                        (button, value) -> this.pendingEnabled = value));

        this.addRenderableWidget(CycleButton.builder((Boolean value) -> value ? ON : OFF, this.pendingSubfolders)
                .withValues(true, false)
                .create(left, 136, 300, 20, Component.literal("Subfolder per server/world"),
                        (button, value) -> this.pendingSubfolders = value));

        // Done / Cancel
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> saveAndClose())
                .bounds(this.width / 2 - 154, this.height - 28, 150, 20).build());

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
                .bounds(this.width / 2 + 4, this.height - 28, 150, 20).build());
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.folderEdit);
    }

    @Override
    public void resize(int width, int height) {
        String typed = this.folderEdit.getValue();
        this.init(width, height);
        this.folderEdit.setValue(typed);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.lastScreen);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int left = this.width / 2 - 150;
        graphics.centeredText(this.font, this.title, this.width / 2, 17, -1);
        graphics.text(this.font, FOLDER_LABEL, left + 1, 40, LABEL_COLOR);
        this.folderEdit.extractRenderState(graphics);
        if (this.errorText != null) {
            graphics.centeredText(this.font, this.errorText, this.width / 2, 166, ERROR_COLOR);
        }
    }

    // ---------------------------------------------------------------

    private void saveAndClose() {
        String path = cleanPath(this.folderEdit.getValue());

        if (!path.isEmpty()) {
            String problem = checkFolder(new File(path));
            if (problem != null) {
                this.errorText = Component.literal(problem);
                return; // stay on the screen so the player can fix it
            }
            path = new File(path).getAbsolutePath();
        }

        ModConfig config = ModConfig.get();
        config.folder = path;
        config.enabled = this.pendingEnabled;
        config.perWorldSubfolders = this.pendingSubfolders;
        ModConfig.save();
        this.onClose();
    }

    private void openCurrentFolder() {
        String path = cleanPath(this.folderEdit.getValue());
        File dir = path.isEmpty() ? new File(this.minecraft.gameDirectory, "screenshots") : new File(path);

        String problem = checkFolder(dir);
        if (problem != null) {
            this.errorText = Component.literal(problem);
            return;
        }
        openInFileExplorer(dir);
    }

    /** Removes spaces and quotes around a pasted path. */
    static String cleanPath(String raw) {
        String path = raw.trim();
        if (path.length() >= 2 && path.startsWith("\"") && path.endsWith("\"")) {
            path = path.substring(1, path.length() - 1).trim();
        }
        return path;
    }

    /** Returns a message if the folder can't be used, or null if it's fine. Creates it if missing. */
    static @Nullable String checkFolder(File dir) {
        if (!dir.isAbsolute()) return "Use a full path, like D:\\Pictures\\Minecraft";
        if (!dir.exists() && !dir.mkdirs()) return "Couldn't create that folder.";
        if (!dir.isDirectory() || !dir.canWrite()) return "Minecraft can't save to that folder.";
        return null;
    }

    /** Opens the folder in Explorer / Finder / the Linux file manager. */
    private static void openInFileExplorer(File dir) {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String[] command;
        if (os.contains("win")) {
            command = new String[]{"explorer.exe", dir.getAbsolutePath()};
        } else if (os.contains("mac")) {
            command = new String[]{"open", dir.getAbsolutePath()};
        } else {
            command = new String[]{"xdg-open", dir.getAbsolutePath()};
        }
        try {
            new ProcessBuilder(command).start();
        } catch (Exception e) {
            ScreenshotLocationClient.LOGGER.warn("Couldn't open folder {}", dir, e);
        }
    }
}
