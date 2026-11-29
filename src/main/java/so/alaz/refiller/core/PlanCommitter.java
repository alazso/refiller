package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Applies a plan on the thread that owns the inventories. A plan is refused unless its slots still
 * hold the stacks it was built from and it conserves items. After writing, every slot is read back;
 * if one does not hold the planned stack, every slot is restored and the commit fails.
 */
public final class PlanCommitter {
    public enum Outcome { COMMITTED, NOTHING, STALE, NOT_CONSERVED, REJECTED }

    private PlanCommitter() {
    }

    public static Outcome commit(Plan plan) {
        List<SlotChange> changes = plan.changes();
        if (changes.isEmpty()) {
            return Outcome.NOTHING;
        }
        for (SlotChange change : changes) {
            if (!ItemStack.matches(change.view().get(change.index()), change.before())) {
                return Outcome.STALE;
            }
        }
        if (!ItemTally.conserves(changes)) {
            return Outcome.NOT_CONSERVED;
        }
        for (SlotChange change : changes) {
            change.view().set(change.index(), change.after().copy());
        }
        boolean accepted = true;
        for (SlotChange change : changes) {
            if (!ItemStack.matches(change.view().get(change.index()), change.after())) {
                accepted = false;
                break;
            }
        }
        if (!accepted) {
            for (int i = changes.size() - 1; i >= 0; i--) {
                SlotChange change = changes.get(i);
                change.view().set(change.index(), change.before().copy());
            }
        }
        Set<StorageView> touched = Collections.newSetFromMap(new IdentityHashMap<>());
        for (SlotChange change : changes) {
            if (touched.add(change.view())) {
                change.view().markChanged();
            }
        }
        return accepted ? Outcome.COMMITTED : Outcome.REJECTED;
    }
}
