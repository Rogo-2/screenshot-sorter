package rogo.screenshotlocation.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import rogo.screenshotlocation.ScreenshotSaver;

import java.nio.file.Path;

@Mixin(NativeImage.class)
public class NativeImageMixin {

    /**
     * Every PNG Minecraft saves goes through writeToFile(Path).
     * Right before it's written, we check if it's going into the default screenshots
     * folder - and if so, change where it goes. This catches screenshots taken by
     * other clients/mods (like Dawn) that skip Minecraft's normal screenshot code.
     */
    @ModifyVariable(
            method = "writeToFile(Ljava/nio/file/Path;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private Path screenshotlocation$redirectScreenshot(Path file) {
        return ScreenshotSaver.redirectIfScreenshot(file);
    }
}
