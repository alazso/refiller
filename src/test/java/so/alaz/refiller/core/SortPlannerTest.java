package so.alaz.refiller.core;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import so.alaz.refiller.MinecraftTest;
import so.alaz.refiller.config.SortMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class SortPlannerTest extends MinecraftTest {

    private static SortPlanner.Result sort(SimpleContainer container, SortMode mode) {
        SortPlanner.Result result = SortPlanner.plan(ContainerView.of(container), SortOrder.of(mode));
        if (result.refusal() == SortPlanner.Refusal.NONE && !result.plan().isEmpty()) {
            assertThat(PlanCommitter.commit(result.plan())).isEqualTo(PlanCommitter.Outcome.COMMITTED);
        }
        return result;
    }

    private static List<Item> itemsIn(SimpleContainer container) {
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.getItem(i).isEmpty()) {
                items.add(container.getItem(i).getItem());
            }
        }
        return items;
    }

    @Test
    void nameSortOrdersAlphabeticallyAndCompacts() {
        SimpleContainer container = TestContainers.of(
            new ItemStack(Items.STONE, 30), ItemStack.EMPTY, new ItemStack(Items.APPLE, 2),
            new ItemStack(Items.STONE, 50), new ItemStack(Items.DIRT, 1));

        sort(container, SortMode.NAME);

        assertThat(itemsIn(container)).containsExactly(Items.APPLE, Items.DIRT, Items.STONE, Items.STONE);
        assertThat(container.getItem(2).getCount()).isEqualTo(64);
        assertThat(container.getItem(3).getCount()).isEqualTo(16);
        assertThat(container.getItem(4).isEmpty()).isTrue();
    }

    @Test
    void sortingSortedSlotsChangesNothing() {
        ItemStack namedA = new ItemStack(Items.ENCHANTED_BOOK);
        namedA.set(DataComponents.CUSTOM_NAME, Component.literal("Book"));
        ItemStack namedB = new ItemStack(Items.WRITABLE_BOOK);
        namedB.set(DataComponents.CUSTOM_NAME, Component.literal("Book"));
        SimpleContainer container = TestContainers.of(new ItemStack(Items.STONE, 70 - 6), namedA, new ItemStack(Items.STONE, 6),
            namedB, new ItemStack(Items.BREAD, 3), ItemStack.EMPTY);

        for (SortMode mode : SortMode.values()) {
            sort(container, mode);
            SortPlanner.Result again = SortPlanner.plan(ContainerView.of(container), SortOrder.of(mode));
            assertThat(again.refusal()).isEqualTo(SortPlanner.Refusal.NONE);
            assertThat(again.plan().isEmpty()).isTrue();
        }
    }

    @Test
    void variantsKeepTheirComponents() {
        ItemStack named = new ItemStack(Items.STONE, 10);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keep"));
        ItemStack damaged = new ItemStack(Items.IRON_PICKAXE);
        damaged.setDamageValue(17);
        SimpleContainer container = TestContainers.of(new ItemStack(Items.STONE, 10), named, damaged, new ItemStack(Items.IRON_PICKAXE));
        ItemTally before = TestContainers.tally(container);

        sort(container, SortMode.CATEGORY);

        assertThat(TestContainers.tally(container).sameAs(before)).isTrue();
        assertThat(TestContainers.tally(container).kindCount()).isEqualTo(4);
    }

    @Test
    void categorySortGroupsByComponentsWithoutTags() {
        SimpleContainer container = TestContainers.of(
            new ItemStack(Items.STICK), new ItemStack(Items.OAK_LOG), new ItemStack(Items.POTION),
            new ItemStack(Items.BREAD), new ItemStack(Items.IRON_HELMET), new ItemStack(Items.SHIELD),
            new ItemStack(Items.DIAMOND_PICKAXE));

        sort(container, SortMode.CATEGORY);

        assertThat(itemsIn(container)).containsExactly(Items.DIAMOND_PICKAXE, Items.SHIELD, Items.IRON_HELMET,
            Items.BREAD, Items.POTION, Items.OAK_LOG, Items.STICK);
    }

    @Test
    void aSmallerSlotLimitSplitsStacks() {
        SimpleContainer container = TestContainers.limited(4, 10);
        container.setItem(0, new ItemStack(Items.STONE, 7));
        container.setItem(2, new ItemStack(Items.STONE, 8));

        sort(container, SortMode.NAME);

        assertThat(container.getItem(0).getCount()).isEqualTo(10);
        assertThat(container.getItem(1).getCount()).isEqualTo(5);
    }

    @Test
    void stacksThatDoNotFitAreRefusedWithoutChanges() {
        SimpleContainer container = TestContainers.limited(2, 1);
        container.setItem(0, new ItemStack(Items.STONE, 1));
        container.setItem(1, new ItemStack(Items.DIRT, 1));
        SimpleContainer tight = TestContainers.filtered(2, stack -> stack.is(Items.STONE));
        tight.setItem(0, new ItemStack(Items.DIRT, 1));
        tight.setItem(1, new ItemStack(Items.STONE, 1));

        SortPlanner.Result result = sort(tight, SortMode.NAME);

        assertThat(result.refusal()).isEqualTo(SortPlanner.Refusal.DOES_NOT_FIT);
        assertThat(tight.getItem(0).is(Items.DIRT)).isTrue();
        assertThat(tight.getItem(1).is(Items.STONE)).isTrue();
    }

    @Test
    void randomSortsConserveItems() {
        List<Item> items = List.of(Items.STONE, Items.DIRT, Items.ENDER_PEARL, Items.DIAMOND_SWORD, Items.BREAD, Items.POTION);
        Random random = new Random(42L);
        for (int round = 0; round < 200; round++) {
            SimpleContainer container = new SimpleContainer(27);
            for (int i = 0; i < 27; i++) {
                if (random.nextBoolean()) {
                    ItemStack stack = new ItemStack(items.get(random.nextInt(items.size())));
                    stack.setCount(1 + random.nextInt(stack.getMaxStackSize()));
                    container.setItem(i, stack);
                }
            }
            ItemTally before = TestContainers.tally(container);
            SortMode mode = SortMode.values()[random.nextInt(SortMode.values().length)];

            SortPlanner.Result result = sort(container, mode);

            assertThat(result.refusal()).isEqualTo(SortPlanner.Refusal.NONE);
            assertThat(TestContainers.tally(container).sameAs(before)).isTrue();
        }
    }
}
