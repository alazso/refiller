package so.alaz.refiller.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import so.alaz.refiller.config.SortMode;

import java.util.Comparator;
import java.util.Locale;

/** Locale-independent stack orderings for each {@link SortMode}. */
public final class SortOrder {
    private static final Comparator<ItemStack> BY_NAME =
        Comparator.comparing(stack -> stack.getHoverName().getString().toLowerCase(Locale.ROOT));
    private static final Comparator<ItemStack> BY_ID =
        Comparator.comparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());

    private SortOrder() {
    }

    public static Comparator<ItemStack> of(SortMode mode) {
        return switch (mode) {
            case NAME -> BY_NAME.thenComparing(BY_ID);
            case CATEGORY -> Comparator.comparing(SortCategory::of).thenComparing(BY_NAME).thenComparing(BY_ID);
        };
    }
}
