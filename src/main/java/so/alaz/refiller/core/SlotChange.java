package so.alaz.refiller.core;

import net.minecraft.world.item.ItemStack;

/** One planned slot write. {@code before} and {@code after} are private copies. */
public record SlotChange(StorageView view, int index, ItemStack before, ItemStack after) {
}
