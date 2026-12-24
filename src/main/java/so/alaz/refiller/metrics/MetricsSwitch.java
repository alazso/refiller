package so.alaz.refiller.metrics;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.config.ServerPolicyManager;

/**
 * The {@code metrics} switches in {@code config/refiller.json} and {@code config/refiller-server.json}.
 * A dedicated server reads only the server file. A client reads both, and off in either wins.
 */
public final class MetricsSwitch {
    private MetricsSwitch() {
    }

    public static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    public static boolean enabledByConfig(boolean client) {
        boolean server = ServerPolicyManager.get().metrics();
        return client ? server && ClientConfigManager.get().metrics : server;
    }

    /**
     * Stops a running context on a client when the config now turns metrics off. Nothing more is sent,
     * not even a last batch. Turning metrics back on takes effect at the next game start.
     */
    public static void apply() {
        if (!isClient() || enabledByConfig(true) || !RefillerMetrics.backendActive()) {
            return;
        }
        RefillerFastStats.stop();
        Refiller.LOGGER.info("Metrics turned off; FastStats is stopped until the next game start");
    }
}
