package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Applies a plan on the thread that owns the inventories. A plan is refused unless its slots still
 * hold the stacks it was built from and it conserves items. After writing, every slot is read back;
 * if one does not hold the planned stack, or a write throws, every slot is restored and the commit
 * fails.
 */
public final class PlanCommitter {
    public enum Outcome { COMMITTED, NOTHING, STALE, NOT_CONSERVED, REJECTED }

    /** An outcome and, for {@link Outcome#STALE} and {@link Outcome#REJECTED}, the view whose slot failed. */
    public record Result(Outcome outcome, StorageView failedView) {
    }

    private PlanCommitter() {
    }

    public static Outcome commit(Plan plan) {
        return commitDetailed(plan).outcome();
    }

    /**
     * Like {@link #commit}, and names the view that failed. A write that throws is undone like a
     * rejected one, then the exception is rethrown.
     */
    public static Result commitDetailed(Plan plan) {
        List<SlotChange> changes = plan.changes();
        if (changes.isEmpty()) {
            return new Result(Outcome.NOTHING, null);
        }
        for (SlotChange change : changes) {
            if (!ItemStack.matches(change.view().get(change.index()), change.before())) {
                return new Result(Outcome.STALE, change.view());
            }
        }
        if (!ItemTally.conserves(changes)) {
            return new Result(Outcome.NOT_CONSERVED, null);
        }
        int written = 0;
        try {
            for (SlotChange change : changes) {
                written++;
                change.view().set(change.index(), change.after().copy());
            }
        } catch (RuntimeException failure) {
            RuntimeException restoreFailure = restore(changes, written);
            if (restoreFailure != null) {
                failure.addSuppressed(restoreFailure);
            }
            markChanged(changes);
            throw failure;
        }
        StorageView failed = null;
        for (SlotChange change : changes) {
            if (!ItemStack.matches(change.view().get(change.index()), change.after())) {
                failed = change.view();
                break;
            }
        }
        RuntimeException restoreFailure = failed == null ? null : restore(changes, changes.size());
        markChanged(changes);
        if (restoreFailure != null) {
            throw restoreFailure;
        }
        return failed == null ? new Result(Outcome.COMMITTED, null) : new Result(Outcome.REJECTED, failed);
    }

    /**
     * Puts back the first {@code count} slots in reverse order, attempting each even if another throws.
     * Returns the first failure, or null.
     */
    private static RuntimeException restore(List<SlotChange> changes, int count) {
        RuntimeException first = null;
        for (int i = count - 1; i >= 0; i--) {
            SlotChange change = changes.get(i);
            try {
                change.view().set(change.index(), change.before().copy());
            } catch (RuntimeException failure) {
                if (first == null) {
                    first = failure;
                }
            }
        }
        return first;
    }

    private static void markChanged(List<SlotChange> changes) {
        Set<StorageView> touched = Collections.newSetFromMap(new IdentityHashMap<>());
        for (SlotChange change : changes) {
            if (touched.add(change.view())) {
                change.view().markChanged();
            }
        }
    }
}
