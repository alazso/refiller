package sh.redkey.refiller.client;

import sh.redkey.refiller.config.ConfigManager;
import sh.redkey.refiller.client.keybind.Keybinds;
import sh.redkey.refiller.network.RefillerPackets;
import net.fabricmc.api.ClientModInitializer;

public class RefillerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        System.out.println("[Refiller] Client initializing...");
        ConfigManager.load();
        System.out.println("[Refiller] Config loaded");
        Keybinds.register();
        System.out.println("[Refiller] Keybinds registered");
        RefillerPackets.registerClient();
        System.out.println("[Refiller] Client initialized successfully!");
    }
}

