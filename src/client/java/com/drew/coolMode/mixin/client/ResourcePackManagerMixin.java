package com.drew.coolMode.mixin.client;

import com.drew.coolMode.client.CoolModeClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;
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

@Mixin(ResourcePackManager.class)
public class ResourcePackManagerMixin {

    @Mutable
    @Shadow
    private Map<String, ResourcePackProfile> profiles;

    @Mutable
    @Shadow
    private List<ResourcePackProfile> enabled;

    @Inject(method = "scanPacks", at = @At("RETURN"))
    private void injectMsPack(CallbackInfo ci) {
        ResourcePackProfile profile = CoolModeClient.getMsPackProfile();
        if (profile == null) return;

        // Re-add to profiles (scanPacks rebuilds it from scratch, dropping our pack)
        Map<String, ResourcePackProfile> mutableProfiles = new LinkedHashMap<>(this.profiles);
        mutableProfiles.put(CoolModeClient.PACK_NAME, profile);
        this.profiles = mutableProfiles;

        // Re-add to enabled if the pack should be active.
        // scanPacks rebuilds enabled from IDs, but our profile wasn't in profiles yet
        // when buildEnabledProfiles ran, so it was silently dropped.
        if (CoolModeClient.msPackEnabled && !this.enabled.contains(profile)) {
            List<ResourcePackProfile> mutableEnabled = new ArrayList<>(this.enabled);
            mutableEnabled.add(profile);
            this.enabled = mutableEnabled;
        }
    }
}
