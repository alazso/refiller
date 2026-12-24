package so.alaz.refiller.metrics;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counters keyed by a fixed set of names. Keys are created up front and never removed, so an
 * increment racing a flush always lands on the counter the flush commits.
 */
final class CounterMap {
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();
    private final List<String> keys;

    CounterMap(List<String> keys) {
        this.keys = List.copyOf(keys);
        for (String key : this.keys) {
            counters.put(key, new Counter());
        }
    }

    void inc(String key) {
        Counter counter = counters.get(key);
        if (counter != null) {
            counter.inc();
        }
    }

    /** The non-zero counts, in key order. */
    Map<String, Long> peek() {
        Map<String, Long> snapshot = new LinkedHashMap<>();
        for (String key : keys) {
            long value = counters.get(key).peek();
            if (value > 0) {
                snapshot.put(key, value);
            }
        }
        return snapshot;
    }

    void commit() {
        for (Counter counter : counters.values()) {
            counter.commit();
        }
    }
}
