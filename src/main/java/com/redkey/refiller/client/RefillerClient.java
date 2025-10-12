package com.redkey.refiller.client;

import com.redkey.refiller.config.ConfigManager;
import com.redkey.refiller.client.keybind.Keybinds;
import com.redkey.refiller.network.RefillerPackets;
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

