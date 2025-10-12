package com.redkey.refiller.client.keybind;

import com.redkey.refiller.RefillerMod;
import com.redkey.refiller.config.RefillerConfig;
import com.redkey.refiller.network.RefillerPackets;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class Keybinds {
    private static KeyBinding quickstack;
    private static final net.minecraft.client.option.KeyBinding.Category CATEGORY = 
        net.minecraft.client.option.KeyBinding.Category.create(RefillerMod.id("category"));

    public static void register() {
        System.out.println("[Refiller] Registering keybind for QuickStack (default: K)");
        quickstack = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.refiller.quickstack",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,             // default K
                CATEGORY
        ));
        System.out.println("[Refiller] Keybind registered: " + quickstack.getTranslationKey());

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (quickstack.wasPressed()) {
                System.out.println("[Refiller] QuickStack keybind pressed!");
                if (RefillerConfig.get().enabled) {
                    System.out.println("[Refiller] Config enabled, sending QuickStack request");
                    RefillerPackets.sendQuickStackRequest();
                } else {
                    System.out.println("[Refiller] Config disabled, ignoring keybind");
                }
            }
        });
        System.out.println("[Refiller] Keybind tick event handler registered");
    }
}

