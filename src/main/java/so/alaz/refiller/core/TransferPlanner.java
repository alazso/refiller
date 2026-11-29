package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Plans moving stacks from one view into another without touching either. */
public final class TransferPlanner {
    private TransferPlanner() {
    }

    /**
     * Moves each eligible source stack into matching partial stacks of {@code dest} first, then into
     * empty slots that accept it. Merges only stacks with the same item and components, and never
     * fills a slot beyond {@link StorageView#capacity}.
     */
    public static Plan plan(StorageView source, StorageView dest, Predicate<ItemStack> eligible) {
        ItemStack[] src = snapshot(source);
        ItemStack[] dst = snapshot(dest);
        int moved = 0;
        for (int i = 0; i < src.length; i++) {
            ItemStack s = src[i];
            if (s.isEmpty() || !source.canExtract(i) || !eligible.test(s)) {
                continue;
            }
            int start = s.getCount();
            for (int j = 0; j < dst.length && !s.isEmpty(); j++) {
                ItemStack d = dst[j];
                if (d.isEmpty() || !ItemStack.isSameItemSameComponents(s, d) || !dest.canInsert(j, s)) {
                    continue;
                }
                int room = dest.capacity(j, s) - d.getCount();
                if (room > 0) {
                    int n = Math.min(room, s.getCount());
                    d.grow(n);
                    s.shrink(n);
                }
            }
            for (int j = 0; j < dst.length && !s.isEmpty(); j++) {
                if (!dst[j].isEmpty() || !dest.canInsert(j, s)) {
                    continue;
                }
                int cap = dest.capacity(j, s);
                if (cap > 0) {
                    int n = Math.min(cap, s.getCount());
                    dst[j] = s.copyWithCount(n);
                    s.shrink(n);
                }
            }
            moved += start - s.getCount();
            src[i] = s.isEmpty() ? ItemStack.EMPTY : s;
        }
        if (moved == 0) {
            return Plan.EMPTY;
        }
        List<SlotChange> changes = new ArrayList<>();
        diff(source, src, changes);
        diff(dest, dst, changes);
        return new Plan(changes, moved);
    }

    static ItemStack[] snapshot(StorageView view) {
        ItemStack[] copy = new ItemStack[view.size()];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = view.get(i).copy();
        }
        return copy;
    }

    static void diff(StorageView view, ItemStack[] planned, List<SlotChange> out) {
        for (int i = 0; i < planned.length; i++) {
            ItemStack current = view.get(i);
            if (!ItemStack.matches(current, planned[i])) {
                out.add(new SlotChange(view, i, current.copy(), planned[i].copy()));
            }
        }
    }
}
