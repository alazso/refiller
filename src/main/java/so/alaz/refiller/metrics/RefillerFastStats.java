package so.alaz.refiller.metrics;

import dev.faststats.Attributes;
import dev.faststats.ErrorTracker;
import dev.faststats.FastStatsContext;
import dev.faststats.Metrics;
import dev.faststats.SimpleContext;
import dev.faststats.data.Metric;
import dev.faststats.fabric.FastStatsFabric;
import net.fabricmc.loader.api.FabricLoader;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.config.ClientConfig;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.config.ServerPolicyManager;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Holds every FastStats type Refiller uses. Fabric loads one FastStats copy for every mod that nests
 * one, which may be another mod's version, so callers reach this class only through a direct call
 * inside a guard that catches {@link LinkageError}, or after {@link RefillerMetrics#backendActive()}
 * is true.
 *
 * <p>The project token is read by FastStats from {@code META-INF/faststats/refiller.token}. FastStats
 * makes the context ready and shuts it down itself.
 */
public final class RefillerFastStats {
    private static final List<String> OPTIONAL_MODS = List.of("cloth-config", "modmenu", "common-protection-api");

    private static volatile FastStatsContext context;
    private static ErrorTracker tracker;

    private RefillerFastStats() {
    }

    /** Creates the context once. Throws when FastStats cannot be used here; the caller logs and continues. */
    public static synchronized void start(boolean client) {
        if (context != null) {
            return;
        }
        ErrorTracker created = null;
        FastStatsContext built;
        try {
            created = ErrorTracker.contextAware();
            created.addExclusionRule((thread, error) -> !ErrorReporter.hasOwnFrame(error));
            maskLocalPaths(created);
            built = FastStatsFabric.builder(Refiller.MOD_ID)
                .requireConsent()
                .metrics(factory -> registerMetrics(factory, client))
                .errorTrackerService(created)
                .build();
        } catch (Throwable failure) {
            if (created != null) {
                try {
                    created.detachErrorContext();
                } catch (Throwable detachFailure) {
                    failure.addSuppressed(detachFailure);
                }
            }
            throw failure;
        }
        if (!((SimpleContext) built).isEnabled()) {
            created.detachErrorContext();
            Refiller.LOGGER.warn("This build has no FastStats project token; continuing without metrics");
            return;
        }
        tracker = created;
        context = built;
        RefillerMetrics.backendActive(true);
        ErrorReporter.attach(RefillerFastStats::report);
    }

    /** Stops for good without a last batch. A stopped context cannot start again in this process. */
    static synchronized void stop() {
        FastStatsContext current = context;
        if (current == null) {
            return;
        }
        context = null;
        RefillerMetrics.backendActive(false);
        ErrorReporter.detach();
        try {
            ((SimpleContext) current).stopSubmission();
        } catch (LinkageError failure) {
            Refiller.LOGGER.warn("FastStats could not stop submission before shutting down ({})", failure.toString());
        }
        current.shutdown();
        if (tracker != null) {
            tracker.detachErrorContext();
            tracker = null;
        }
    }

    /**
     * Replaces the game directory and the home directory in error messages, before FastStats' own
     * masks run. FastStats masks a home path only up to the first space in the profile name.
     */
    static void maskLocalPaths(ErrorTracker target) {
        maskPath(target, FabricLoader.getInstance().getGameDir(), "<game dir>");
        String home = System.getProperty("user.home");
        if (home != null && !home.isBlank()) {
            maskPath(target, Path.of(home), "<home>");
        }
    }

    private static void maskPath(ErrorTracker target, Path path, String replacement) {
        String text = path.toAbsolutePath().normalize().toString();
        if (text.length() > 3) {
            target.anonymize(Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE), replacement);
        }
    }

    private static void report(String source, Throwable error) {
        FastStatsContext current = context;
        if (current == null) {
            return;
        }
        current.errorTrackerService().ifPresent(service -> service.globalErrorTracker()
            .trackError(error)
            .handled(true)
            .attributes(Attributes.empty().put("source", source)));
    }

    private static Metrics registerMetrics(Metrics.Factory factory, boolean client) {
        factory
            .addMetric(Metric.numberMap("quickstack_results", () -> RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_RESULTS)))
            .addMetric(Metric.numberMap("sort_results", () -> RefillerMetrics.peek(RefillerMetrics.SORT_RESULTS)))
            .addMetric(Metric.number("items_quickstacked", RefillerMetrics.ITEMS_QUICKSTACKED::peek))
            .addMetric(Metric.number("containers_quickstacked", RefillerMetrics.CONTAINERS_QUICKSTACKED::peek))
            .addMetric(Metric.number("items_sorted", RefillerMetrics.ITEMS_SORTED::peek))
            .addMetric(Metric.numberMap("sorts_by_mode", () -> RefillerMetrics.peek(RefillerMetrics.SORTS_BY_MODE)))
            .addMetric(Metric.numberMap("sorts_by_target", () -> RefillerMetrics.peek(RefillerMetrics.SORTS_BY_TARGET)))
            .addMetric(Metric.numberMap("quickstack_deposit_policies",
                () -> RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_DEPOSIT_POLICIES)))
            .addMetric(Metric.numberMap("player_joins", () -> RefillerMetrics.peek(RefillerMetrics.PLAYER_JOINS)))
            .addMetric(Metric.stringArray("optional_mods", RefillerFastStats::optionalMods));
        if (client) {
            factory
                .addMetric(Metric.numberMap("quickstack_triggers", () -> RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_TRIGGERS)))
                .addMetric(Metric.numberMap("sort_triggers", () -> RefillerMetrics.peek(RefillerMetrics.SORT_TRIGGERS)))
                .addMetric(Metric.number("sort_mode_switches", RefillerMetrics.SORT_MODE_SWITCHES::peek))
                .addMetric(Metric.number("server_missing", RefillerMetrics.SERVER_MISSING::peek))
                .addMetric(Metric.string("sort_mode", () -> name(clientConfig().sortMode)))
                .addMetric(Metric.string("sort_scope", () -> name(clientConfig().sortScope)))
                .addMetric(Metric.string("deposit_policy", () -> name(clientConfig().depositPolicy)))
                .addMetric(Metric.number("quickstack_range", () -> clientConfig().range))
                .addMetric(Metric.number("quickstack_range_y", () -> clientConfig().rangeY))
                .addMetric(Metric.bool("refiller_enabled", () -> clientConfig().enabled))
                .addMetric(Metric.bool("keep_hotbar", () -> clientConfig().ignoreHotbar))
                .addMetric(Metric.bool("show_buttons", () -> clientConfig().showButtons))
                .addMetric(Metric.bool("double_click_sort", () -> clientConfig().enableDoubleClickSort))
                .addMetric(Metric.bool("middle_click_sort", () -> clientConfig().enableMiddleClickSort))
                .addMetric(Metric.bool("play_sound", () -> clientConfig().playSound))
                .addMetric(Metric.bool("show_messages", () -> clientConfig().showToast));
        } else {
            factory
                .addMetric(Metric.bool("server_enabled", () -> serverPolicy().enabled()))
                .addMetric(Metric.number("max_horizontal_range", () -> serverPolicy().maxHorizontalRange()))
                .addMetric(Metric.number("max_vertical_range", () -> serverPolicy().maxVerticalRange()))
                .addMetric(Metric.number("max_containers_per_operation", () -> serverPolicy().maxContainersPerOperation()))
                .addMetric(Metric.number("request_cooldown_ticks", () -> serverPolicy().requestCooldownTicks()))
                .addMetric(Metric.number("max_operations_per_tick", () -> serverPolicy().maxOperationsPerTick()))
                .addMetric(Metric.bool("allow_empty_container_deposit", () -> serverPolicy().allowEmptyContainerDeposit()));
        }
        return factory.onFlush(RefillerMetrics::commitAll).create();
    }

    private static String[] optionalMods() {
        FabricLoader loader = FabricLoader.getInstance();
        return OPTIONAL_MODS.stream().filter(loader::isModLoaded).toArray(String[]::new);
    }

    private static ClientConfig clientConfig() {
        return ClientConfigManager.get();
    }

    private static ServerPolicy serverPolicy() {
        return ServerPolicyManager.get();
    }

    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
