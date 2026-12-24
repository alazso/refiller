package so.alaz.refiller;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.config.ServerPolicyManager;
import so.alaz.refiller.metrics.ErrorReporter;
import so.alaz.refiller.metrics.MetricsSwitch;
import so.alaz.refiller.metrics.RefillerFastStats;
import so.alaz.refiller.network.RefillerPayloads;
import so.alaz.refiller.server.RefillerServerNetworking;

import java.util.ServiceConfigurationError;

public final class RefillerMod implements ModInitializer {
    @Override
    public void onInitialize() {
        boolean client = MetricsSwitch.isClient();
        ServerPolicyManager.load();
        if (client) {
            ClientConfigManager.load();
        }
        if (MetricsSwitch.enabledByConfig(client)) {
            // This class names no FastStats type, so it links even when FastStats cannot be used.
            try {
                RefillerFastStats.start(client);
            } catch (RuntimeException | LinkageError | ServiceConfigurationError failure) {
                Refiller.LOGGER.warn("FastStats is unavailable; continuing without metrics ({})", failure.toString());
            }
        }
        ErrorReporter.closeStartup();
        RefillerPayloads.register();
        RefillerServerNetworking.register();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            ServerPolicyManager.load();
            MetricsSwitch.apply();
        });
    }
}
