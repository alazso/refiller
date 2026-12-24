package so.alaz.refiller.metrics;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Reports a recovered failure to FastStats, at most once per source per process. Names no FastStats
 * class: the FastStats context installs a sink when it starts.
 *
 * <p>Config files are read before the metrics switch is known, so reports raised during start-up are
 * held until {@link #closeStartup} decides: delivered if a context started, dropped otherwise.
 */
public final class ErrorReporter {
    static final String OWN_PACKAGE_PREFIX = "so.alaz.refiller.";

    private static final Deque<Pending> PENDING = new ArrayDeque<>();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private static volatile BiConsumer<String, Throwable> sink;
    private static boolean startupOpen = true;

    private record Pending(String source, Throwable error) {
    }

    private ErrorReporter() {
    }

    public static void report(String source, Throwable error) {
        BiConsumer<String, Throwable> current = sink;
        if (current != null) {
            if (REPORTED.add(source)) {
                deliver(current, source, error);
            }
            return;
        }
        synchronized (PENDING) {
            if (startupOpen && REPORTED.add(source)) {
                PENDING.add(new Pending(source, error));
            }
        }
    }

    /** Installs the sink a running FastStats context reports through, and delivers what start-up held. */
    static void attach(BiConsumer<String, Throwable> target) {
        sink = target;
        Pending next;
        while (true) {
            synchronized (PENDING) {
                next = PENDING.poll();
            }
            if (next == null) {
                return;
            }
            deliver(target, next.source(), next.error());
        }
    }

    static void detach() {
        sink = null;
    }

    /** Ends start-up: anything still held is dropped, and later reports without a sink are dropped too. */
    public static void closeStartup() {
        synchronized (PENDING) {
            startupOpen = false;
            PENDING.clear();
        }
    }

    /**
     * Whether the throwable or one of its causes has a stack frame in this mod's package. Visits each
     * cause once, because a cause chain can cycle.
     */
    static boolean hasOwnFrame(Throwable error) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable current = error; current != null && visited.add(current); current = current.getCause()) {
            for (StackTraceElement frame : current.getStackTrace()) {
                if (frame.getClassName().startsWith(OWN_PACKAGE_PREFIX)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void deliver(BiConsumer<String, Throwable> target, String source, Throwable error) {
        try {
            target.accept(source, error);
        } catch (Throwable ignored) {
            // Reporting an error must never raise one.
        }
    }

    static void resetForTests() {
        synchronized (PENDING) {
            PENDING.clear();
            REPORTED.clear();
            startupOpen = true;
        }
        sink = null;
    }
}
