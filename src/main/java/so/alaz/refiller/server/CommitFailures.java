package so.alaz.refiller.server;

import so.alaz.refiller.core.PlanCommitter;
import so.alaz.refiller.metrics.ErrorReporter;

import java.util.Locale;

/**
 * Reports a commit that left inventories unchanged. Each one points at a planner bug or a container
 * that does not keep what it is given. The report names the operation and the class backing the
 * slot that failed, never a position, a player or an inventory's contents.
 */
final class CommitFailures {
    private CommitFailures() {
    }

    static void report(String operation, PlanCommitter.Result result) {
        PlanCommitter.Outcome outcome = result.outcome();
        if (outcome == PlanCommitter.Outcome.COMMITTED || outcome == PlanCommitter.Outcome.NOTHING) {
            return;
        }
        String name = outcome.name().toLowerCase(Locale.ROOT);
        String where = result.failedView() == null ? "the planned changes" : result.failedView().describe();
        ErrorReporter.report("commit:" + operation + ":" + name,
            new IllegalStateException(operation + " commit " + name + " for " + where));
    }
}
