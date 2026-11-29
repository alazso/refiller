package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Plans compacting and ordering the stacks of one view. */
public final class SortPlanner {
    public enum Refusal { NONE, RESTRICTED_SLOT, DOES_NOT_FIT }

    public record Result(Plan plan, Refusal refusal) {
        static Result refused(Refusal refusal) {
            return new Result(Plan.EMPTY, refusal);
        }
    }

    private SortPlanner() {
    }

    /**
     * Merges stacks with the same item and components, orders them with {@code order} (ties keep the
     * order they were first seen in, so sorting sorted slots changes nothing), and assigns them to the
     * slots from the first. The plan is refused when a non-empty slot may not be taken from or the
     * stacks do not fit the slots.
     */
    public static Result plan(StorageView view, Comparator<ItemStack> order) {
        int size = view.size();
        List<ItemStack> kinds = new ArrayList<>();
        List<long[]> totals = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ItemStack stack = view.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!view.canExtract(i)) {
                return Result.refused(Refusal.RESTRICTED_SLOT);
            }
            int k = indexOf(kinds, stack);
            if (k < 0) {
                kinds.add(stack.copyWithCount(1));
                totals.add(new long[]{stack.getCount()});
            } else {
                totals.get(k)[0] += stack.getCount();
            }
        }

        List<ItemStack> stacks = new ArrayList<>();
        for (int k = 0; k < kinds.size(); k++) {
            ItemStack kind = kinds.get(k);
            int limit = smallestCapacity(view, kind);
            if (limit <= 0) {
                return Result.refused(Refusal.DOES_NOT_FIT);
            }
            long remaining = totals.get(k)[0];
            while (remaining > 0) {
                int n = (int) Math.min(limit, remaining);
                stacks.add(kind.copyWithCount(n));
                remaining -= n;
            }
        }
        if (stacks.size() > size) {
            return Result.refused(Refusal.DOES_NOT_FIT);
        }
        stacks.sort(order.thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));

        ItemStack[] planned = new ItemStack[size];
        for (int i = 0; i < size; i++) {
            ItemStack target = i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY;
            if (!target.isEmpty() && (!view.canInsert(i, target) || target.getCount() > view.capacity(i, target))) {
                return Result.refused(Refusal.DOES_NOT_FIT);
            }
            planned[i] = target;
        }
        List<SlotChange> changes = new ArrayList<>();
        TransferPlanner.diff(view, planned, changes);
        int moved = 0;
        for (SlotChange change : changes) {
            moved += change.after().getCount();
        }
        return new Result(new Plan(changes, moved), Refusal.NONE);
    }

    private static int indexOf(List<ItemStack> kinds, ItemStack stack) {
        for (int k = 0; k < kinds.size(); k++) {
            if (ItemStack.isSameItemSameComponents(kinds.get(k), stack)) {
                return k;
            }
        }
        return -1;
    }

    private static int smallestCapacity(StorageView view, ItemStack kind) {
        int limit = kind.getMaxStackSize();
        for (int i = 0; i < view.size(); i++) {
            limit = Math.min(limit, view.capacity(i, kind));
        }
        return limit;
    }
}
