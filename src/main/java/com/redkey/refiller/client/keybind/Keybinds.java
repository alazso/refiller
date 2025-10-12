package sh.redkey.refiller.client.keybind;

import sh.redkey.refiller.RefillerMod;
import sh.redkey.refiller.config.RefillerConfig;
import sh.redkey.refiller.network.RefillerPackets;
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
        System.out.println("[Refiller] Keybind registered successfully");

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (quickstack.wasPressed()) {
                if (RefillerConfig.get().enabled) {
                    RefillerPackets.sendQuickStackRequest();
                }
            }
        });
    }
}

