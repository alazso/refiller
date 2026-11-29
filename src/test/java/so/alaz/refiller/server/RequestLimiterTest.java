package so.alaz.refiller.server;

import org.junit.jupiter.api.Test;
import so.alaz.refiller.network.OperationType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RequestLimiterTest {
    private final UUID alex = UUID.randomUUID();
    private final UUID sam = UUID.randomUUID();

    @Test
    void aRepeatWithinTheCooldownIsRefused() {
        RequestLimiter limiter = new RequestLimiter();

        assertThat(limiter.tryAcquire(alex, OperationType.QUICKSTACK, 100, 10, 8)).isTrue();
        assertThat(limiter.tryAcquire(alex, OperationType.QUICKSTACK, 105, 10, 8)).isFalse();
        assertThat(limiter.tryAcquire(alex, OperationType.QUICKSTACK, 110, 10, 8)).isTrue();
    }

    @Test
    void operationsAndPlayersHaveSeparateCooldowns() {
        RequestLimiter limiter = new RequestLimiter();

        assertThat(limiter.tryAcquire(alex, OperationType.QUICKSTACK, 100, 10, 8)).isTrue();
        assertThat(limiter.tryAcquire(alex, OperationType.SORT, 100, 10, 8)).isTrue();
        assertThat(limiter.tryAcquire(sam, OperationType.QUICKSTACK, 100, 10, 8)).isTrue();
    }

    @Test
    void theTickBudgetCapsEveryoneTogether() {
        RequestLimiter limiter = new RequestLimiter();

        assertThat(limiter.tryAcquire(alex, OperationType.QUICKSTACK, 100, 0, 1)).isTrue();
        assertThat(limiter.tryAcquire(sam, OperationType.QUICKSTACK, 100, 0, 1)).isFalse();
        assertThat(limiter.tryAcquire(sam, OperationType.QUICKSTACK, 101, 0, 1)).isTrue();
    }

    @Test
    void forgettingAPlayerClearsTheirCooldown() {
        RequestLimiter limiter = new RequestLimiter();
        limiter.tryAcquire(alex, OperationType.SORT, 100, 1000, 8);

        limiter.forget(alex);

        assertThat(limiter.tryAcquire(alex, OperationType.SORT, 101, 1000, 8)).isTrue();
    }
}
