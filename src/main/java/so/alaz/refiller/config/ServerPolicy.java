package so.alaz.refiller.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** Server limits, stored in {@code config/refiller-server.json}. Clients cannot change them. */
public record ServerPolicy(
    boolean enabled,
    int maxHorizontalRange,
    int maxVerticalRange,
    int maxContainersPerOperation,
    int requestCooldownTicks,
    int maxOperationsPerTick,
    boolean allowEmptyContainerDeposit,
    boolean metrics
) {
    public static final int SCHEMA_VERSION = 1;
    public static final int HARD_MAX_RANGE = 16;
    public static final int HARD_MAX_RANGE_Y = 8;
    public static final int HARD_MAX_CONTAINERS = 256;

    public static ServerPolicy defaults() {
        return new ServerPolicy(true, HARD_MAX_RANGE, HARD_MAX_RANGE_Y, 64, 10, 8, true, true);
    }

    public record Parsed(ServerPolicy policy, List<String> warnings) {
    }

    public static Parsed fromJson(JsonObject json) {
        List<String> w = new ArrayList<>();
        ServerPolicy d = defaults();
        ServerPolicy p = new ServerPolicy(
            ConfigIO.getBool(json, "enabled", d.enabled, w),
            ConfigIO.getInt(json, "maxHorizontalRange", d.maxHorizontalRange, 1, HARD_MAX_RANGE, w),
            ConfigIO.getInt(json, "maxVerticalRange", d.maxVerticalRange, 1, HARD_MAX_RANGE_Y, w),
            ConfigIO.getInt(json, "maxContainersPerOperation", d.maxContainersPerOperation, 1, HARD_MAX_CONTAINERS, w),
            ConfigIO.getInt(json, "requestCooldownTicks", d.requestCooldownTicks, 0, 200, w),
            ConfigIO.getInt(json, "maxOperationsPerTick", d.maxOperationsPerTick, 1, 64, w),
            ConfigIO.getBool(json, "allowEmptyContainerDeposit", d.allowEmptyContainerDeposit, w),
            ConfigIO.getMetrics(json, w));
        return new Parsed(p, w);
    }

    public JsonElement toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("schemaVersion", SCHEMA_VERSION);
        o.addProperty("enabled", enabled);
        o.addProperty("maxHorizontalRange", maxHorizontalRange);
        o.addProperty("maxVerticalRange", maxVerticalRange);
        o.addProperty("maxContainersPerOperation", maxContainersPerOperation);
        o.addProperty("requestCooldownTicks", requestCooldownTicks);
        o.addProperty("maxOperationsPerTick", maxOperationsPerTick);
        o.addProperty("allowEmptyContainerDeposit", allowEmptyContainerDeposit);
        o.addProperty("metrics", metrics);
        return o;
    }

    public ServerPolicy withMetrics(boolean on) {
        return new ServerPolicy(enabled, maxHorizontalRange, maxVerticalRange, maxContainersPerOperation,
            requestCooldownTicks, maxOperationsPerTick, allowEmptyContainerDeposit, on);
    }
}
