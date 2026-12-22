package rogo.screenshotlocation.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rogo.screenshotlocation.ScreenshotSaver;

import java.io.File;
import java.util.function.Consumer;

@Mixin(Screenshot.class)
public class ScreenshotMixin {

    /**
     * Runs right when Minecraft starts saving a screenshot.
     * If a custom folder is set, we take the screenshot the same way vanilla does
     * and save it ourselves, then cancel vanilla's version.
     */
    @Inject(
            method = "grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void screenshotlocation$customFolder(File workDir, @Nullable String forceName, RenderTarget target,
                                                        int downscaleFactor, Consumer<Component> callback, CallbackInfo ci) {
        // forceName is used for special screenshots (like panoramas) - leave those alone
        if (forceName != null) return;

        File dir = ScreenshotSaver.resolveDirectory(workDir);
        if (dir == null) return;

        ci.cancel();
        Screenshot.takeScreenshot(target, downscaleFactor, image -> ScreenshotSaver.save(image, dir, callback));
    }
}
