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

    // Sorting options
    public SortMode sortMode = SortMode.NAME;
    public boolean requireModifierToScroll = false;     // Require CTRL to scroll through sort modes
    public boolean enableDoubleClickSort = true;        // Double-click empty slot to sort
    public boolean sortHighlightedItem = true;          // Only sort inventory under cursor

    // Serverless fallback (server without mod): limit to current open container only
    public boolean fallbackOpenContainerOnly = true;

    private static RefillerConfig INSTANCE = new RefillerConfig();
    public static RefillerConfig get() { return INSTANCE; }
    public static void set(RefillerConfig c) { INSTANCE = c; }
}

