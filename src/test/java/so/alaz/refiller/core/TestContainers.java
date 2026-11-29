package so.alaz.refiller.core;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

final class TestContainers {
    private TestContainers() {
    }

    static SimpleContainer of(ItemStack... stacks) {
        SimpleContainer container = new SimpleContainer(stacks.length);
        for (int i = 0; i < stacks.length; i++) {
            container.setItem(i, stacks[i]);
        }
        return container;
    }

    /** A container that holds at most {@code limit} of anything per slot. */
    static SimpleContainer limited(int size, int limit) {
        return new SimpleContainer(size) {
            @Override
            public int getMaxStackSize() {
                return limit;
            }
        };
    }

    /** A container that refuses stacks failing {@code accepts}. */
    static SimpleContainer filtered(int size, Predicate<ItemStack> accepts) {
        return new SimpleContainer(size) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return accepts.test(stack);
            }
        };
    }

    /** A container that silently stores at most {@code clamp} items per slot whatever it is given. */
    static SimpleContainer clamping(int size, int clamp) {
        return new SimpleContainer(size) {
            @Override
            public void setItem(int slot, ItemStack stack) {
                super.setItem(slot, stack.isEmpty() ? stack : stack.copyWithCount(Math.min(clamp, stack.getCount())));
            }
        };
    }

    static long total(SimpleContainer... containers) {
        long total = 0;
        for (SimpleContainer container : containers) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                total += container.getItem(i).getCount();
            }
        }
        return total;
    }

    static ItemTally tally(SimpleContainer... containers) {
        ItemTally tally = new ItemTally();
        for (SimpleContainer container : containers) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                tally.add(container.getItem(i));
            }
        }
        return tally;
    }
}
