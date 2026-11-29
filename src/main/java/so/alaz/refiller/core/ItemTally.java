package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Item counts keyed by exact item and component identity. */
public final class ItemTally {
    private final List<ItemStack> kinds = new ArrayList<>();
    private final List<long[]> counts = new ArrayList<>();

    public void add(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (int i = 0; i < kinds.size(); i++) {
            if (ItemStack.isSameItemSameComponents(kinds.get(i), stack)) {
                counts.get(i)[0] += stack.getCount();
                return;
            }
        }
        kinds.add(stack.copyWithCount(1));
        counts.add(new long[]{stack.getCount()});
    }

    public long count(ItemStack kind) {
        for (int i = 0; i < kinds.size(); i++) {
            if (ItemStack.isSameItemSameComponents(kinds.get(i), kind)) {
                return counts.get(i)[0];
            }
        }
        return 0;
    }

    public int kindCount() {
        return kinds.size();
    }

    public boolean sameAs(ItemTally other) {
        if (kindCount() != other.kindCount()) {
            return false;
        }
        for (int i = 0; i < kinds.size(); i++) {
            if (other.count(kinds.get(i)) != counts.get(i)[0]) {
                return false;
            }
        }
        return true;
    }

    /** Whether the writes in {@code changes} keep every item and component identity's total unchanged. */
    public static boolean conserves(List<SlotChange> changes) {
        ItemTally before = new ItemTally();
        ItemTally after = new ItemTally();
        for (SlotChange change : changes) {
            before.add(change.before());
            after.add(change.after());
        }
        return before.sameAs(after);
    }
}
