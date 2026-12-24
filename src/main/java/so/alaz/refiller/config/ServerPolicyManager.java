package so.alaz.refiller.config;

import net.fabricmc.loader.api.FabricLoader;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.metrics.ErrorReporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ServerPolicyManager {
    public static final String FILE_NAME = "refiller-server.json";

    private static volatile ServerPolicy current = ServerPolicy.defaults();

    private ServerPolicyManager() {
    }

    public static ServerPolicy get() {
        return current;
    }

    /**
     * Reloads the policy. An unreadable file keeps the limits already in effect, with metrics off
     * unless the file's text still says {@code "metrics": true}.
     */
    public static void load() {
        current = load(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME), current);
    }

    public static ServerPolicy load(Path file, ServerPolicy previous) {
        if (!Files.exists(file)) {
            ServerPolicy defaults = ServerPolicy.defaults();
            try {
                ConfigIO.writeAtomic(file, defaults.toJson());
            } catch (IOException e) {
                ErrorReporter.report("config:server:write", e);
                Refiller.LOGGER.warn("Could not write {}: {}", file, e.toString());
            }
            return defaults;
        }
        try {
            ServerPolicy.Parsed parsed = ServerPolicy.fromJson(ConfigIO.read(file));
            for (String warning : parsed.warnings()) {
                Refiller.LOGGER.warn("{}: {}", file.getFileName(), warning);
            }
            return parsed.policy();
        } catch (ConfigIO.MalformedConfigException e) {
            ErrorReporter.report("config:server:load", e);
            Refiller.LOGGER.warn("{}; keeping the server limits already in effect", e.getMessage());
            return previous.withMetrics(previous.metrics() && ConfigIO.declaresMetricsOn(file));
        } catch (IOException e) {
            ErrorReporter.report("config:server:read", e);
            Refiller.LOGGER.warn("Could not read {}: {}; keeping the server limits already in effect, with metrics off",
                file, e.toString());
            return previous.withMetrics(false);
        }
    }
}
