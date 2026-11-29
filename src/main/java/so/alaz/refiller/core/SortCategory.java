package so.alaz.refiller.core;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.equipment.Equippable;
import so.alaz.refiller.Refiller;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Category sort groups, in display order. An item belongs to the first category whose
 * {@code refiller:sort_category/<name>} item tag holds it; an item in none of those tags belongs to
 * the first category whose component rule matches it, and otherwise to {@link #MISC}.
 */
public enum SortCategory {
    TOOLS(stack -> stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON)),
    COMBAT(stack -> stack.has(DataComponents.BLOCKS_ATTACKS) || stack.has(DataComponents.PIERCING_WEAPON)
        || stack.has(DataComponents.KINETIC_WEAPON) || stack.getItem() instanceof ProjectileWeaponItem),
    ARMOR(SortCategory::isWornArmor),
    FOOD(stack -> stack.has(DataComponents.FOOD)),
    POTIONS(stack -> stack.has(DataComponents.POTION_CONTENTS)),
    BLOCKS(stack -> stack.getItem() instanceof BlockItem),
    MISC(stack -> true);

    private static final SortCategory[] RULE_ORDER = {COMBAT, ARMOR, TOOLS, FOOD, POTIONS, BLOCKS};

    private final TagKey<Item> tag;
    private final Predicate<ItemStack> rule;

    SortCategory(Predicate<ItemStack> rule) {
        this.tag = TagKey.create(Registries.ITEM, Refiller.id("sort_category/" + name().toLowerCase(Locale.ROOT)));
        this.rule = rule;
    }

    public TagKey<Item> tag() {
        return tag;
    }

    public static SortCategory of(ItemStack stack) {
        for (SortCategory category : values()) {
            if (category != MISC && stack.is(category.tag)) {
                return category;
            }
        }
        for (SortCategory category : RULE_ORDER) {
            if (category.rule.test(stack)) {
                return category;
            }
        }
        return MISC;
    }

    private static boolean isWornArmor(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem) {
            return false;
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
    }
}
