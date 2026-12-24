package so.alaz.refiller.config;

import net.fabricmc.loader.api.FabricLoader;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.metrics.ErrorReporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ClientConfigManager {
    public static final String FILE_NAME = "refiller.json";

    private static volatile ClientConfig current = new ClientConfig();

    private ClientConfigManager() {
    }

    public static ClientConfig get() {
        return current;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static void load() {
        current = load(path());
    }

    public static void save() {
        current = current.sanitized();
        save(path(), current);
    }

    /**
     * Reads {@code file}. A missing file is created with defaults; a legacy file is backed up to
     * {@code refiller.json.v1.bak} and rewritten; an unreadable file is copied to
     * {@code refiller.json.invalid} and left in place while defaults are used, with metrics off unless
     * its text still says {@code "metrics": true}.
     */
    public static ClientConfig load(Path file) {
        if (!Files.exists(file)) {
            ClientConfig defaults = new ClientConfig();
            save(file, defaults);
            return defaults;
        }
        ClientConfig.Parsed parsed;
        try {
            parsed = ClientConfig.fromJson(ConfigIO.read(file));
        } catch (ConfigIO.MalformedConfigException e) {
            ErrorReporter.report("config:client:load", e);
            try {
                Path copy = ConfigIO.backup(file, ".invalid");
                Refiller.LOGGER.warn("{}; copied it to {} and using default settings", e.getMessage(), copy.getFileName());
            } catch (IOException io) {
                Refiller.LOGGER.warn("{}; using default settings", e.getMessage());
            }
            ClientConfig defaults = new ClientConfig();
            defaults.metrics = ConfigIO.declaresMetricsOn(file);
            return defaults;
        } catch (IOException e) {
            ErrorReporter.report("config:client:read", e);
            Refiller.LOGGER.warn("Could not read {}: {}; using default settings with metrics off", file, e.toString());
            ClientConfig defaults = new ClientConfig();
            defaults.metrics = false;
            return defaults;
        }
        for (String warning : parsed.warnings()) {
            Refiller.LOGGER.warn("{}: {}", file.getFileName(), warning);
        }
        if (parsed.newer()) {
            Refiller.LOGGER.warn("{} was written by a newer Refiller; unknown settings are ignored", file.getFileName());
        } else if (parsed.legacy()) {
            try {
                Path copy = ConfigIO.backup(file, ".v1.bak");
                save(file, parsed.config());
                Refiller.LOGGER.info("Migrated {} to schema {}; the previous file is {}", file.getFileName(),
                    ClientConfig.SCHEMA_VERSION, copy.getFileName());
            } catch (IOException e) {
                ErrorReporter.report("config:client:migrate", e);
                Refiller.LOGGER.warn("Could not back up {} before migrating it: {}", file, e.toString());
            }
        }
        return parsed.config();
    }

    public static void save(Path file, ClientConfig config) {
        try {
            ConfigIO.writeAtomic(file, config.toJson());
        } catch (IOException e) {
            ErrorReporter.report("config:client:save", e);
            Refiller.LOGGER.warn("Could not save {}: {}", file, e.toString());
        }
    }
}
