package so.alaz.refiller.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.metrics.RefillerMetrics;

public final class Keybinds {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Refiller.id("category"));

    private Keybinds() {
    }

    public static void register() {
        KeyMapping quickStack = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.refiller.quickstack", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (quickStack.consumeClick()) {
                ClientActions.quickStack(RefillerMetrics.QuickStackTrigger.KEY);
            }
        });
    }
}
