package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

/** An ordered set of slots that an operation may read and, after validation, write. */
public interface StorageView {
    int size();

    /** The live stack in a slot. Callers copy it before changing it. */
    ItemStack get(int index);

    /** Whether the slot accepts this stack at all, ignoring how much room is left. */
    boolean canInsert(int index, ItemStack stack);

    /** Whether an operation may take the stack currently in the slot. */
    default boolean canExtract(int index) {
        return true;
    }

    /** The largest count of this stack the slot holds. */
    int capacity(int index, ItemStack stack);

    void set(int index, ItemStack stack);

    void markChanged();

    /** The class name of what backs these slots, for diagnostics. Names no position, player or contents. */
    default String describe() {
        return getClass().getName();
    }

    default boolean isEmpty() {
        for (int i = 0; i < size(); i++) {
            if (!get(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
