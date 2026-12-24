package so.alaz.refiller.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Menu slots, so the menu's own placement and pickup rules apply. */
public final class SlotListView implements StorageView {
    private final List<Slot> slots;
    private final Player player;

    public SlotListView(List<Slot> slots, Player player) {
        this.slots = List.copyOf(slots);
        this.player = player;
    }

    @Override
    public int size() {
        return slots.size();
    }

    @Override
    public String describe() {
        return slots.isEmpty() ? "no slots" : slots.getFirst().container.getClass().getName();
    }

    @Override
    public ItemStack get(int index) {
        return slots.get(index).getItem();
    }

    @Override
    public boolean canInsert(int index, ItemStack stack) {
        Slot slot = slots.get(index);
        return slot.isActive() && slot.mayPlace(stack);
    }

    @Override
    public boolean canExtract(int index) {
        Slot slot = slots.get(index);
        return slot.isActive() && slot.mayPickup(player) && slot.allowModification(player);
    }

    @Override
    public int capacity(int index, ItemStack stack) {
        return Math.min(slots.get(index).getMaxStackSize(stack), stack.getMaxStackSize());
    }

    @Override
    public void set(int index, ItemStack stack) {
        slots.get(index).set(stack);
    }

    @Override
    public void markChanged() {
        for (Slot slot : slots) {
            slot.setChanged();
        }
    }
}
