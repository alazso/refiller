package so.alaz.refiller.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

/** Client preferences, stored in {@code config/refiller.json}. The server treats every value as a request. */
public final class ClientConfig {
    public static final int SCHEMA_VERSION = 2;
    public static final int MIN_RANGE = 1;
    public static final int MAX_RANGE = ServerPolicy.HARD_MAX_RANGE;
    public static final int MAX_RANGE_Y = ServerPolicy.HARD_MAX_RANGE_Y;

    public boolean enabled = true;
    public int range = 6;
    public int rangeY = 3;
    public boolean ignoreHotbar = true;
    public DepositPolicy depositPolicy = DepositPolicy.MATCHING_ONLY;
    public boolean playSound = true;
    public boolean showToast = true;
    public SortMode sortMode = SortMode.NAME;
    public SortScope sortScope = SortScope.HOVERED;
    public boolean enableDoubleClickSort = true;
    public boolean enableMiddleClickSort = true;
    public boolean showButtons = true;
    public boolean metrics = true;

    /** The result of reading a file: the sanitized config, what was corrected, and whether it was a legacy file. */
    public record Parsed(ClientConfig config, List<String> warnings, boolean legacy, boolean newer) {
    }

    public static Parsed fromJson(JsonObject json) {
        List<String> warnings = new java.util.ArrayList<>();
        ClientConfig d = new ClientConfig();
        ClientConfig c = new ClientConfig();
        int schema = ConfigIO.getInt(json, "schemaVersion", 1, 0, Integer.MAX_VALUE, warnings);
        boolean legacy = !json.has("schemaVersion") || schema < SCHEMA_VERSION;

        c.enabled = ConfigIO.getBool(json, "enabled", d.enabled, warnings);
        c.range = ConfigIO.getInt(json, "range", d.range, MIN_RANGE, MAX_RANGE, warnings);
        c.rangeY = ConfigIO.getInt(json, "rangeY", d.rangeY, MIN_RANGE, MAX_RANGE_Y, warnings);
        c.ignoreHotbar = ConfigIO.getBool(json, "ignoreHotbar", d.ignoreHotbar, warnings);
        c.playSound = ConfigIO.getBool(json, "playSound", d.playSound, warnings);
        c.showToast = ConfigIO.getBool(json, "showToast", d.showToast, warnings);
        c.sortMode = ConfigIO.getEnum(json, "sortMode", SortMode.class, d.sortMode, warnings);
        c.enableDoubleClickSort = ConfigIO.getBool(json, "enableDoubleClickSort", d.enableDoubleClickSort, warnings);
        c.enableMiddleClickSort = ConfigIO.getBool(json, "enableMiddleClickSort", d.enableMiddleClickSort, warnings);
        c.showButtons = ConfigIO.getBool(json, "showButtons", d.showButtons, warnings);
        c.metrics = ConfigIO.getMetrics(json, warnings);

        if (legacy) {
            boolean allowEmpty = ConfigIO.getBool(json, "allowEmptyDeposit", false, warnings);
            c.depositPolicy = allowEmpty ? DepositPolicy.MATCHING_OR_EMPTY_CONTAINER : DepositPolicy.MATCHING_ONLY;
            boolean hovered = ConfigIO.getBool(json, "sortHighlightedItem", true, warnings);
            c.sortScope = hovered ? SortScope.HOVERED : SortScope.BOTH;
        } else {
            c.depositPolicy = ConfigIO.getEnum(json, "depositPolicy", DepositPolicy.class, d.depositPolicy, warnings);
            c.sortScope = ConfigIO.getEnum(json, "sortScope", SortScope.class, d.sortScope, warnings);
        }
        return new Parsed(c, warnings, legacy, schema > SCHEMA_VERSION);
    }

    public JsonElement toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("schemaVersion", SCHEMA_VERSION);
        o.addProperty("enabled", enabled);
        o.addProperty("range", range);
        o.addProperty("rangeY", rangeY);
        o.addProperty("ignoreHotbar", ignoreHotbar);
        o.add("depositPolicy", ConfigIO.enumValue(depositPolicy));
        o.addProperty("playSound", playSound);
        o.addProperty("showToast", showToast);
        o.add("sortMode", ConfigIO.enumValue(sortMode));
        o.add("sortScope", ConfigIO.enumValue(sortScope));
        o.addProperty("enableDoubleClickSort", enableDoubleClickSort);
        o.addProperty("enableMiddleClickSort", enableMiddleClickSort);
        o.addProperty("showButtons", showButtons);
        o.addProperty("metrics", metrics);
        return o;
    }

    public ClientConfig sanitized() {
        return fromJson(toJson().getAsJsonObject()).config();
    }
}
