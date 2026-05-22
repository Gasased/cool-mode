package com.drew.coolMode.mixin.client;

import com.drew.coolMode.client.CoolModeClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Overlay;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public class SplashOverlayMixin {

    @Inject(method = "setOverlay", at = @At("HEAD"), cancellable = true)
    private void suppressPackSwapOverlay(Overlay overlay, CallbackInfo ci) {
        if (CoolModeClient.suppressOverlay && overlay instanceof SplashOverlay) {
            CoolModeClient.suppressOverlay = false;
            ci.cancel();
        }
    }
}
