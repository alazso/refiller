package so.alaz.refiller.metrics;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.LongAdder;

/**
 * A count that survives a rejected submission and is never sent twice.
 *
 * <p>FastStats reads values on its submitter thread, and once more during shutdown on the thread
 * that stops the client or server, possibly while a periodic send is still in flight. Each reading
 * thread therefore holds its own claim: {@link #peek} returns what no other thread has claimed and
 * records that as the caller's claim, and {@link #commit} subtracts only the caller's claim. A
 * thread's next peek replaces its earlier claim, so a submission that failed is read again.
 */
final class Counter {
    private final LongAdder adder = new LongAdder();
    private final Map<Thread, Long> claims = new HashMap<>();

    void inc() {
        adder.increment();
    }

    void add(long amount) {
        if (amount > 0) {
            adder.add(amount);
        }
    }

    synchronized long peek() {
        Thread self = Thread.currentThread();
        claims.keySet().removeIf(thread -> thread != self && !thread.isAlive());
        long claimedElsewhere = 0L;
        for (Map.Entry<Thread, Long> claim : claims.entrySet()) {
            if (claim.getKey() != self) {
                claimedElsewhere += claim.getValue();
            }
        }
        long value = Math.max(0L, adder.sum() - claimedElsewhere);
        claims.put(self, value);
        return value;
    }

    synchronized void commit() {
        Long claim = claims.remove(Thread.currentThread());
        if (claim != null) {
            adder.add(-claim);
        }
    }
}
