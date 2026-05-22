package com.drew.coolMode.mixin.client;

import com.drew.coolMode.client.CoolModeClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Mixin(ResourcePackManager.class)
public class ResourcePackManagerMixin {

    private static final Logger LOGGER = LoggerFactory.getLogger("cool-mode");

    @Mutable
    @Shadow
    private Map<String, ResourcePackProfile> profiles;

    @Mutable
    @Shadow
    private List<ResourcePackProfile> enabled;

    @Inject(method = "scanPacks", at = @At("RETURN"))
    private void injectMsPack(CallbackInfo ci) {
        ResourcePackProfile profile = CoolModeClient.getMsPackProfile();

        // Log caller so we know what triggered this scanPacks()
        StackTraceElement[] stack = Thread.currentThread().getStackTrace();
        StringBuilder caller = new StringBuilder();
        for (int i = 2; i < Math.min(8, stack.length); i++) {
            caller.append("\n  at ").append(stack[i]);
        }
        LOGGER.info("[cool-mode] scanPacks() called, msPackEnabled={}, profile={}{}",
            CoolModeClient.msPackEnabled, profile != null ? "present" : "null", caller);

        if (profile == null) return;

        // Re-add to profiles (scanPacks rebuilds it from scratch, dropping our pack)
        Map<String, ResourcePackProfile> mutableProfiles = new LinkedHashMap<>(this.profiles);
        mutableProfiles.put(CoolModeClient.PACK_NAME, profile);
        this.profiles = mutableProfiles;

        // Re-add to enabled if the pack should be active.
        if (CoolModeClient.msPackEnabled && !this.enabled.contains(profile)) {
            List<ResourcePackProfile> mutableEnabled = new ArrayList<>(this.enabled);
            mutableEnabled.add(profile);
            this.enabled = mutableEnabled;
            LOGGER.info("[cool-mode] injected pack into enabled list (size now {}). Enabled IDs: {}",
                mutableEnabled.size(),
                mutableEnabled.stream().map(ResourcePackProfile::getId).collect(Collectors.joining(", ")));
        } else {
            LOGGER.info("[cool-mode] pack NOT added to enabled (msPackEnabled={}, alreadyContains={})",
                CoolModeClient.msPackEnabled, this.enabled.contains(profile));
        }
    }
}
