package so.alaz.refiller.metrics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;

class CounterTest {

    @Test
    void peekLeavesTheCountInPlace() {
        Counter counter = new Counter();
        counter.add(3);

        assertThat(counter.peek()).isEqualTo(3);
        assertThat(counter.peek()).isEqualTo(3);
    }

    @Test
    void commitKeepsIncrementsMadeAfterTheRead() {
        Counter counter = new Counter();
        counter.add(5);
        counter.peek();
        counter.inc();
        counter.inc();

        counter.commit();

        assertThat(counter.peek()).isEqualTo(2);
    }

    @Test
    void commitWithoutAReadSubtractsNothing() {
        Counter counter = new Counter();
        counter.add(4);

        counter.commit();

        assertThat(counter.peek()).isEqualTo(4);
    }

    @Test
    void repeatedCommitSubtractsOnce() {
        Counter counter = new Counter();
        counter.add(4);
        counter.peek();

        counter.commit();
        counter.commit();

        assertThat(counter.peek()).isZero();
    }

    @Test
    void nonPositiveAmountsAreIgnored() {
        Counter counter = new Counter();
        counter.add(0);
        counter.add(-7);

        assertThat(counter.peek()).isZero();
    }

    @Test
    void aMapLeavesZeroKeysOutAndKeepsKeyOrder() {
        CounterMap map = new CounterMap(List.of("b", "a", "c"));
        map.inc("c");
        map.inc("b");
        map.inc("c");
        map.inc("unknown");

        Map<String, Long> snapshot = map.peek();

        assertThat(snapshot).containsExactly(Map.entry("b", 1L), Map.entry("c", 2L));
    }

    @Test
    void aMapCommitKeepsIncrementsMadeAfterTheRead() {
        CounterMap map = new CounterMap(List.of("a"));
        map.inc("a");
        map.peek();
        map.inc("a");

        map.commit();

        assertThat(map.peek()).containsExactly(Map.entry("a", 1L));
    }

    private static long onOtherThread(Callable<Long> action, CountDownLatch release,
                                      List<Thread> started) throws Exception {
        CompletableFuture<Long> result = new CompletableFuture<>();
        Thread thread = new Thread(() -> {
            try {
                result.complete(action.call());
                release.await();
            } catch (Exception e) {
                result.completeExceptionally(e);
            }
        });
        started.add(thread);
        thread.start();
        return result.get();
    }

    @Test
    void aShutdownReadDoesNotResendWhatAnInFlightSubmissionClaimed() throws Exception {
        Counter counter = new Counter();
        counter.add(10);
        CountDownLatch release = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        try {
            long inFlight = onOtherThread(counter::peek, release, threads);
            counter.add(5);

            long shutdownRead = counter.peek();
            counter.commit();

            assertThat(inFlight).isEqualTo(10);
            assertThat(shutdownRead).isEqualTo(5);
        } finally {
            release.countDown();
            for (Thread thread : threads) {
                thread.join();
            }
        }
        assertThat(counter.peek()).isEqualTo(10);
    }

    @Test
    void aClaimFromAThreadThatEndedIsReleased() throws Exception {
        Counter counter = new Counter();
        counter.add(7);
        CountDownLatch release = new CountDownLatch(0);
        List<Thread> threads = new ArrayList<>();
        onOtherThread(counter::peek, release, threads);
        for (Thread thread : threads) {
            thread.join();
        }

        assertThat(counter.peek()).isEqualTo(7);
    }

    @Test
    void aFailedSubmissionIsReadAgainByTheSameThread() {
        Counter counter = new Counter();
        counter.add(3);
        counter.peek();
        counter.add(2);

        assertThat(counter.peek()).isEqualTo(5);
    }
}
