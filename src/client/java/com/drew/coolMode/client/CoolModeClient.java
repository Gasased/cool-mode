package com.drew.coolMode.client;

import com.drew.coolMode.client.pack.InMemoryResourcePack;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.resource.ResourcePackInfo;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackPosition;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.resource.ResourcePackSource;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class CoolModeClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("cool-mode");
    public static final String PACK_NAME = "cool-mode-ms-painted";

    private static KeyBinding testKey;
    private static KeyBinding oneKey;

    public static volatile boolean suppressOverlay = false;
    private static final Map<String, byte[]> cachedPackData = new ConcurrentHashMap<>();
    private static ResourcePackProfile msPackProfile = null;
    public static boolean msPackEnabled = false;

    @Override
    public void onInitializeClient() {
        testKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cool-mode.test",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_0,
            "key.category.cool-mode"
        ));

        oneKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cool-mode.one",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_1,
            "key.category.cool-mode"
        ));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> loadMsPack(client));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (testKey.wasPressed() && client.player != null) {
                disableMsPack(client);
            }
            if (oneKey.wasPressed() && client.player != null) {
                enableMsPack(client);
            }
        });
    }

    private void loadMsPack(MinecraftClient client) {
        Path gameDir = client.runDirectory.toPath().normalize();
        Path zipPath = gameDir.resolve("../../MS Painted for 1.21-1.21.4 (v2.29.1).zip").normalize();
        if (!Files.exists(zipPath)) {
            zipPath = gameDir.resolve("resourcepacks/MS Painted for 1.21-1.21.4 (v2.29.1).zip");
        }
        if (!Files.exists(zipPath)) {
            LOGGER.warn("[cool-mode] MS Painted pack not found");
            return;
        }
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.isDirectory()) {
                    try (InputStream is = zip.getInputStream(entry)) {
                        cachedPackData.put(entry.getName(), is.readAllBytes());
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("[cool-mode] Failed to load MS Painted pack", e);
            return;
        }
        LOGGER.info("[cool-mode] Loaded MS Painted pack into memory ({} entries)", cachedPackData.size());

        ResourcePackInfo info = new ResourcePackInfo(PACK_NAME, Text.literal("MS Painted"), ResourcePackSource.BUILTIN, Optional.empty());
        msPackProfile = ResourcePackProfile.create(
            info,
            new ResourcePackProfile.PackFactory() {
                @Override
                public net.minecraft.resource.ResourcePack open(ResourcePackInfo packInfo) {
                    return new InMemoryResourcePack(cachedPackData);
                }
                @Override
                public net.minecraft.resource.ResourcePack openWithOverlays(ResourcePackInfo packInfo, ResourcePackProfile.Metadata metadata) {
                    return new InMemoryResourcePack(cachedPackData);
                }
            },
            ResourceType.CLIENT_RESOURCES,
            new ResourcePackPosition(false, ResourcePackProfile.InsertionPosition.TOP, false)
        );

        client.getResourcePackManager().scanPacks();
    }

    public static ResourcePackProfile getMsPackProfile() {
        return msPackProfile;
    }

    private void enableMsPack(MinecraftClient client) {
        if (msPackProfile == null || msPackEnabled) return;
        ResourcePackManager manager = client.getResourcePackManager();
        List<String> enabled = new ArrayList<>(manager.getEnabledIds());
        if (!enabled.contains(PACK_NAME)) {
            enabled.add(PACK_NAME);
            manager.setEnabledProfiles(enabled);
        }
        msPackEnabled = true;
        suppressOverlay = true;
        client.reloadResources().thenRunAsync(() -> {
            if (client.world != null) client.worldRenderer.reload();
        }, client::execute);
    }

    private void disableMsPack(MinecraftClient client) {
        if (msPackProfile == null || !msPackEnabled) return;
        ResourcePackManager manager = client.getResourcePackManager();
        List<String> enabled = new ArrayList<>(manager.getEnabledIds());
        enabled.remove(PACK_NAME);
        manager.setEnabledProfiles(enabled);
        msPackEnabled = false;
        suppressOverlay = true;
        client.reloadResources().thenRunAsync(() -> {
            if (client.world != null) client.worldRenderer.reload();
        }, client::execute);
    }
}
