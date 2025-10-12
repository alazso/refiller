package com.redkey.refiller;

import com.redkey.refiller.network.RefillerPackets;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RefillerMod implements ModInitializer {
    public static final String MOD_ID = "refiller";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    
    public static Identifier id(String path) { return Identifier.of(MOD_ID, path); }

    @Override
    public void onInitialize() {
        LOGGER.info("Refiller mod initializing (server-side)...");
        RefillerPackets.registerServer();
        LOGGER.info("Refiller mod initialized successfully!");
    }
}

