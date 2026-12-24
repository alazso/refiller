package so.alaz.refiller.metrics;

import so.alaz.refiller.config.DepositPolicy;
import so.alaz.refiller.config.SortMode;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.ResultStatus;
import so.alaz.refiller.network.SortTarget;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Usage counters reported through FastStats. Names no FastStats class, so gameplay code can count
 * whether or not the nested FastStats mod loaded. Counting is cheap and always on; only the
 * FastStats context decides whether anything is sent.
 */
public final class RefillerMetrics {
    /** Where a QuickStack request started on the client. */
    public enum QuickStackTrigger { KEY, BUTTON }

    /** Where a sort request started on the client. */
    public enum SortTrigger { BUTTON, BUTTON_MIDDLE_CLICK, SLOT_MIDDLE_CLICK, SLOT_DOUBLE_CLICK }

    static final CounterMap QUICKSTACK_RESULTS = new CounterMap(keys(ResultStatus.values()));
    static final CounterMap SORT_RESULTS = new CounterMap(keys(ResultStatus.values()));
    static final Counter ITEMS_QUICKSTACKED = new Counter();
    static final Counter CONTAINERS_QUICKSTACKED = new Counter();
    static final Counter ITEMS_SORTED = new Counter();
    static final CounterMap SORTS_BY_MODE = new CounterMap(keys(SortMode.values()));
    static final CounterMap SORTS_BY_TARGET = new CounterMap(keys(SortTarget.values()));
    static final CounterMap QUICKSTACK_DEPOSIT_POLICIES = new CounterMap(keys(DepositPolicy.values()));
    static final CounterMap PLAYER_JOINS = new CounterMap(List.of("with_refiller", "without_refiller"));

    static final CounterMap QUICKSTACK_TRIGGERS = new CounterMap(keys(QuickStackTrigger.values()));
    static final CounterMap SORT_TRIGGERS = new CounterMap(keys(SortTrigger.values()));
    static final Counter SORT_MODE_SWITCHES = new Counter();
    static final Counter SERVER_MISSING = new Counter();

    private static final List<Counter> COUNTERS = List.of(ITEMS_QUICKSTACKED, CONTAINERS_QUICKSTACKED, ITEMS_SORTED,
        SORT_MODE_SWITCHES, SERVER_MISSING);
    private static final List<CounterMap> COUNTER_MAPS = List.of(QUICKSTACK_RESULTS, SORT_RESULTS, SORTS_BY_MODE,
        SORTS_BY_TARGET, QUICKSTACK_DEPOSIT_POLICIES, PLAYER_JOINS, QUICKSTACK_TRIGGERS, SORT_TRIGGERS);

    private static volatile boolean backendActive;

    private RefillerMetrics() {
    }

    /** Whether a FastStats context is running. Safe to read when the nested FastStats mod is absent. */
    public static boolean backendActive() {
        return backendActive;
    }

    static void backendActive(boolean active) {
        backendActive = active;
    }

    /** Counts one request the server handled, by its committed result. Server thread. */
    public static void operationCompleted(OperationResult result) {
        OperationType operation = result.operationType();
        ResultStatus status = result.resultStatus();
        if (operation == null || status == null) {
            return;
        }
        if (operation == OperationType.QUICKSTACK) {
            QUICKSTACK_RESULTS.inc(key(status));
            if (status == ResultStatus.SUCCESS) {
                ITEMS_QUICKSTACKED.add(result.itemsMoved());
                CONTAINERS_QUICKSTACKED.add(result.containers());
            }
        } else {
            SORT_RESULTS.inc(key(status));
            if (status == ResultStatus.SUCCESS) {
                ITEMS_SORTED.add(result.itemsMoved());
            }
        }
    }

    /** Counts the deposit policy a QuickStack that ran asked for. Server thread. */
    public static void quickStackCompleted(int depositPolicy, ResultStatus status) {
        if (status != ResultStatus.SUCCESS && status != ResultStatus.NOTHING_TO_DO) {
            return;
        }
        DepositPolicy policy = DepositPolicy.byId(depositPolicy);
        if (policy != null) {
            QUICKSTACK_DEPOSIT_POLICIES.inc(key(policy));
        }
    }

    /** Counts the mode and target of a sort that ran. Server thread. */
    public static void sortCompleted(int sortMode, int target, ResultStatus status) {
        if (status != ResultStatus.SUCCESS && status != ResultStatus.NOTHING_TO_DO) {
            return;
        }
        SortMode mode = SortMode.byId(sortMode);
        SortTarget sortTarget = SortTarget.byId(target);
        if (mode != null) {
            SORTS_BY_MODE.inc(key(mode));
        }
        if (sortTarget != null) {
            SORTS_BY_TARGET.inc(key(sortTarget));
        }
    }

    /** Counts a player joining, by whether their client speaks this Refiller protocol. Server thread. */
    public static void playerJoined(boolean withRefiller) {
        PLAYER_JOINS.inc(withRefiller ? "with_refiller" : "without_refiller");
    }

    /** Counts a QuickStack request the client sent. Client thread. */
    public static void quickStackSent(QuickStackTrigger trigger) {
        QUICKSTACK_TRIGGERS.inc(key(trigger));
    }

    /** Counts a sort request the client sent. Client thread. */
    public static void sortSent(SortTrigger trigger) {
        SORT_TRIGGERS.inc(key(trigger));
    }

    /** Counts a right-click on a sort button. Client thread. */
    public static void sortModeSwitched() {
        SORT_MODE_SWITCHES.inc();
    }

    /** Counts a gesture refused because the server does not run this Refiller protocol. Client thread. */
    public static void serverMissing() {
        SERVER_MISSING.inc();
    }

    /** Subtracts what the accepted submission read. Called by FastStats after a successful send. */
    static void commitAll() {
        for (Counter counter : COUNTERS) {
            counter.commit();
        }
        for (CounterMap map : COUNTER_MAPS) {
            map.commit();
        }
    }

    static Map<String, Long> peek(CounterMap map) {
        return map.peek();
    }

    private static List<String> keys(Enum<?>[] values) {
        return Arrays.stream(values).map(RefillerMetrics::key).toList();
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
