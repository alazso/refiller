package com.redkey.refiller.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.*;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .enableComplexMapKeySerialization() // Support enums
        .create();
    private static File file() { return new File("./config/refiller.json"); }

    public static void load() {
        try {
            var f = file();
            if (!f.exists()) { save(); return; }
            try (var r = new FileReader(f)) {
                var cfg = GSON.fromJson(r, RefillerConfig.class);
                if (cfg == null) cfg = new RefillerConfig();
                // Ensure sortMode is never null
                if (cfg.sortMode == null) cfg.sortMode = SortMode.NAME;
                RefillerConfig.set(cfg);
            }
        } catch (Exception e) { 
            System.err.println("[Refiller] Error loading config, using defaults");
            e.printStackTrace(); 
        }
    }

    public static void save() {
        try {
            var f = file();
            f.getParentFile().mkdirs();
            try (var w = new FileWriter(f)) {
                GSON.toJson(RefillerConfig.get(), w);
            }
        } catch (Exception e) { 
            System.err.println("[Refiller] Error saving config");
            e.printStackTrace(); 
        }
    }
}

