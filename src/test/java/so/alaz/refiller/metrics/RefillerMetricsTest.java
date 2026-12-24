package so.alaz.refiller.metrics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import so.alaz.refiller.config.DepositPolicy;
import so.alaz.refiller.config.SortMode;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.ResultStatus;
import so.alaz.refiller.network.SortTarget;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RefillerMetricsTest {

    private static void drain() {
        RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_RESULTS);
        RefillerMetrics.peek(RefillerMetrics.SORT_RESULTS);
        RefillerMetrics.peek(RefillerMetrics.SORTS_BY_MODE);
        RefillerMetrics.peek(RefillerMetrics.SORTS_BY_TARGET);
        RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_DEPOSIT_POLICIES);
        RefillerMetrics.peek(RefillerMetrics.PLAYER_JOINS);
        RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_TRIGGERS);
        RefillerMetrics.peek(RefillerMetrics.SORT_TRIGGERS);
        RefillerMetrics.ITEMS_QUICKSTACKED.peek();
        RefillerMetrics.CONTAINERS_QUICKSTACKED.peek();
        RefillerMetrics.ITEMS_SORTED.peek();
        RefillerMetrics.SORT_MODE_SWITCHES.peek();
        RefillerMetrics.SERVER_MISSING.peek();
        RefillerMetrics.commitAll();
    }

    @BeforeEach
    void reset() {
        drain();
    }

    @Test
    void aSuccessfulQuickStackCountsItsItemsAndContainers() {
        RefillerMetrics.operationCompleted(OperationResult.of(OperationType.QUICKSTACK, ResultStatus.SUCCESS, 70, 2));
        RefillerMetrics.operationCompleted(OperationResult.of(OperationType.QUICKSTACK, ResultStatus.RATE_LIMITED));

        assertThat(RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_RESULTS))
            .containsExactly(Map.entry("success", 1L), Map.entry("rate_limited", 1L));
        assertThat(RefillerMetrics.ITEMS_QUICKSTACKED.peek()).isEqualTo(70);
        assertThat(RefillerMetrics.CONTAINERS_QUICKSTACKED.peek()).isEqualTo(2);
        assertThat(RefillerMetrics.peek(RefillerMetrics.SORT_RESULTS)).isEmpty();
    }

    @Test
    void aFailedSortCountsItsStatusButNoItems() {
        RefillerMetrics.operationCompleted(OperationResult.of(OperationType.SORT, ResultStatus.FAILED, 12, 0));

        assertThat(RefillerMetrics.peek(RefillerMetrics.SORT_RESULTS)).containsExactly(Map.entry("failed", 1L));
        assertThat(RefillerMetrics.ITEMS_SORTED.peek()).isZero();
    }

    @Test
    void unknownIdsAreNotCounted() {
        RefillerMetrics.operationCompleted(new OperationResult(99, 0, 1, 1));
        RefillerMetrics.operationCompleted(new OperationResult(OperationType.SORT.ordinal(), 99, 1, 1));
        RefillerMetrics.sortCompleted(99, 99, ResultStatus.SUCCESS);
        RefillerMetrics.quickStackCompleted(99, ResultStatus.SUCCESS);

        assertThat(RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_RESULTS)).isEmpty();
        assertThat(RefillerMetrics.peek(RefillerMetrics.SORT_RESULTS)).isEmpty();
        assertThat(RefillerMetrics.peek(RefillerMetrics.SORTS_BY_MODE)).isEmpty();
        assertThat(RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_DEPOSIT_POLICIES)).isEmpty();
    }

    @Test
    void modesTargetsAndPoliciesCountOnlyWhenTheOperationRan() {
        RefillerMetrics.sortCompleted(SortMode.CATEGORY.ordinal(), SortTarget.BOTH.ordinal(), ResultStatus.NOTHING_TO_DO);
        RefillerMetrics.sortCompleted(SortMode.NAME.ordinal(), SortTarget.PLAYER.ordinal(), ResultStatus.DENIED);
        RefillerMetrics.quickStackCompleted(DepositPolicy.MATCHING_OR_EMPTY_CONTAINER.ordinal(), ResultStatus.SUCCESS);
        RefillerMetrics.quickStackCompleted(DepositPolicy.MATCHING_ONLY.ordinal(), ResultStatus.DISABLED);

        assertThat(RefillerMetrics.peek(RefillerMetrics.SORTS_BY_MODE)).containsExactly(Map.entry("category", 1L));
        assertThat(RefillerMetrics.peek(RefillerMetrics.SORTS_BY_TARGET)).containsExactly(Map.entry("both", 1L));
        assertThat(RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_DEPOSIT_POLICIES))
            .containsExactly(Map.entry("matching_or_empty_container", 1L));
    }

    @Test
    void clientGesturesAndJoinsAreCountedByKind() {
        RefillerMetrics.quickStackSent(RefillerMetrics.QuickStackTrigger.KEY);
        RefillerMetrics.sortSent(RefillerMetrics.SortTrigger.SLOT_DOUBLE_CLICK);
        RefillerMetrics.sortSent(RefillerMetrics.SortTrigger.SLOT_DOUBLE_CLICK);
        RefillerMetrics.sortModeSwitched();
        RefillerMetrics.serverMissing();
        RefillerMetrics.playerJoined(false);

        assertThat(RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_TRIGGERS)).containsExactly(Map.entry("key", 1L));
        assertThat(RefillerMetrics.peek(RefillerMetrics.SORT_TRIGGERS)).containsExactly(Map.entry("slot_double_click", 2L));
        assertThat(RefillerMetrics.SORT_MODE_SWITCHES.peek()).isEqualTo(1);
        assertThat(RefillerMetrics.SERVER_MISSING.peek()).isEqualTo(1);
        assertThat(RefillerMetrics.peek(RefillerMetrics.PLAYER_JOINS)).containsExactly(Map.entry("without_refiller", 1L));
    }

    @Test
    void commitAllSubtractsOnlyWhatWasRead() {
        RefillerMetrics.operationCompleted(OperationResult.of(OperationType.QUICKSTACK, ResultStatus.SUCCESS, 5, 1));
        RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_RESULTS);
        RefillerMetrics.ITEMS_QUICKSTACKED.peek();
        RefillerMetrics.CONTAINERS_QUICKSTACKED.peek();
        RefillerMetrics.operationCompleted(OperationResult.of(OperationType.QUICKSTACK, ResultStatus.SUCCESS, 3, 1));

        RefillerMetrics.commitAll();

        assertThat(RefillerMetrics.peek(RefillerMetrics.QUICKSTACK_RESULTS)).containsExactly(Map.entry("success", 1L));
        assertThat(RefillerMetrics.ITEMS_QUICKSTACKED.peek()).isEqualTo(3);
    }
}
