package com.redkey.refiller.config;

public class RefillerConfig {
    public boolean enabled = true;

    // Search radius (cube)
    public int range = 6;           // x/z radius
    public int rangeY = 3;          // vertical

    // Behavior
    public boolean ignoreHotbar = true;
    public boolean allowEmptyDeposit = false; // if false: only into chests already containing that item
    public boolean playSound = true;
    public boolean showToast = true;

    // Serverless fallback (server without mod): limit to current open container only
    public boolean fallbackOpenContainerOnly = true;

    private static RefillerConfig INSTANCE = new RefillerConfig();
    public static RefillerConfig get() { return INSTANCE; }
    public static void set(RefillerConfig c) { INSTANCE = c; }
}

