package so.alaz.refiller.core;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;
import java.util.stream.IntStream;

/** Slots of a {@link Container}, addressed by container slot index. */
public final class ContainerView implements StorageView {
    private final Container container;
    private final int[] slots;
    private final Predicate<ItemStack> accepts;

    private ContainerView(Container container, int[] slots, Predicate<ItemStack> accepts) {
        this.container = container;
        this.slots = slots;
        this.accepts = accepts;
    }

    public static ContainerView of(Container container) {
        return range(container, 0, container.getContainerSize());
    }

    public static ContainerView range(Container container, int fromInclusive, int toExclusive) {
        return new ContainerView(container, IntStream.range(fromInclusive, toExclusive).toArray(), stack -> true);
    }

    /** The main inventory (slots 9 to 35), preceded by the hotbar (0 to 8) when it is included. Never armor or offhand. */
    public static ContainerView playerStorage(Inventory inventory, boolean includeHotbar) {
        int from = includeHotbar ? 0 : Inventory.getSelectionSize();
        return range(inventory, from, Inventory.INVENTORY_SIZE);
    }

    public static ContainerView playerMain(Inventory inventory) {
        return range(inventory, Inventory.getSelectionSize(), Inventory.INVENTORY_SIZE);
    }

    public ContainerView withRule(Predicate<ItemStack> rule) {
        return new ContainerView(container, slots, accepts.and(rule));
    }

    public Container container() {
        return container;
    }

    @Override
    public String describe() {
        return container.getClass().getName();
    }

    public int containerSlot(int index) {
        return slots[index];
    }

    @Override
    public int size() {
        return slots.length;
    }

    @Override
    public ItemStack get(int index) {
        return container.getItem(slots[index]);
    }

    @Override
    public boolean canInsert(int index, ItemStack stack) {
        return accepts.test(stack) && container.canPlaceItem(slots[index], stack);
    }

    @Override
    public int capacity(int index, ItemStack stack) {
        return Math.min(container.getMaxStackSize(stack), stack.getMaxStackSize());
    }

    @Override
    public void set(int index, ItemStack stack) {
        container.setItem(slots[index], stack);
    }

    @Override
    public void markChanged() {
        container.setChanged();
    }
}
