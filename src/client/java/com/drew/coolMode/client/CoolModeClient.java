package com.drew.coolMode.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CoolModeClient implements ClientModInitializer {

    private static KeyBinding testKey;
    private static KeyBinding oneKey;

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

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (testKey.wasPressed() && client.player != null) {
                client.player.sendMessage(Text.literal("test"), false);
            }
            if (oneKey.wasPressed() && client.player != null) {
                client.player.sendMessage(Text.literal("1"), false);
            }
        });
    }
}
