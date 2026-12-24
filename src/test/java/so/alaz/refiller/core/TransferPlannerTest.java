package so.alaz.refiller.core;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import so.alaz.refiller.MinecraftTest;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferPlannerTest extends MinecraftTest {

    private static Plan planAndCommit(SimpleContainer source, SimpleContainer dest) {
        Plan plan = TransferPlanner.plan(ContainerView.of(source), ContainerView.of(dest), stack -> true);
        if (!plan.isEmpty()) {
            assertThat(PlanCommitter.commit(plan)).isEqualTo(PlanCommitter.Outcome.COMMITTED);
        }
        return plan;
    }

    @Test
    void aFullDestinationMovesNothing() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 20));
        SimpleContainer dest = TestContainers.of(new ItemStack(Items.STONE, 64), new ItemStack(Items.DIRT, 64));

        Plan plan = planAndCommit(source, dest);

        assertThat(plan.isEmpty()).isTrue();
        assertThat(source.getItem(0).getCount()).isEqualTo(20);
    }

    @Test
    void partialCapacityLeavesTheExactRemainder() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 40));
        SimpleContainer dest = TestContainers.of(new ItemStack(Items.STONE, 50), new ItemStack(Items.DIRT, 1));

        Plan plan = planAndCommit(source, dest);

        assertThat(plan.moved()).isEqualTo(14);
        assertThat(dest.getItem(0).getCount()).isEqualTo(64);
        assertThat(source.getItem(0).getCount()).isEqualTo(26);
    }

    @Test
    void componentVariantsAreNeverMerged() {
        ItemStack named = new ItemStack(Items.STONE, 10);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Special"));
        SimpleContainer source = TestContainers.of(named);
        SimpleContainer dest = TestContainers.of(new ItemStack(Items.STONE, 1), ItemStack.EMPTY);

        planAndCommit(source, dest);

        assertThat(dest.getItem(0).getCount()).isEqualTo(1);
        assertThat(dest.getItem(1).get(DataComponents.CUSTOM_NAME)).isEqualTo(Component.literal("Special"));
        assertThat(dest.getItem(1).getCount()).isEqualTo(10);
    }

    @Test
    void itemStackLimitsAreRespected() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.ENDER_PEARL, 16));
        SimpleContainer dest = TestContainers.of(new ItemStack(Items.ENDER_PEARL, 10), ItemStack.EMPTY, ItemStack.EMPTY);

        planAndCommit(source, dest);

        assertThat(dest.getItem(0).getCount()).isEqualTo(16);
        assertThat(dest.getItem(1).getCount()).isEqualTo(16);
        assertThat(dest.getItem(2).getCount()).isEqualTo(10);
        assertThat(TestContainers.total(source)).isZero();
    }

    @Test
    void unstackableItemsTakeOneSlotEach() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.DIAMOND_SWORD));
        SimpleContainer dest = TestContainers.of(new ItemStack(Items.DIAMOND_SWORD), ItemStack.EMPTY);

        planAndCommit(source, dest);

        assertThat(dest.getItem(0).getCount()).isEqualTo(1);
        assertThat(dest.getItem(1).getCount()).isEqualTo(1);
        assertThat(TestContainers.total(source)).isEqualTo(1);
    }

    @Test
    void aContainerWithASmallerSlotLimitIsNotOverfilled() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 30));
        SimpleContainer dest = TestContainers.limited(2, 8);
        dest.setItem(0, new ItemStack(Items.STONE, 5));

        planAndCommit(source, dest);

        assertThat(dest.getItem(0).getCount()).isEqualTo(8);
        assertThat(dest.getItem(1).getCount()).isEqualTo(8);
        assertThat(source.getItem(0).getCount()).isEqualTo(19);
    }

    @Test
    void aContainerThatRefusesAnItemKeepsItOut() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.SHULKER_BOX), new ItemStack(Items.STONE, 3));
        SimpleContainer dest = TestContainers.filtered(3, stack -> stack.getItem().canFitInsideContainerItems());

        planAndCommit(source, dest);

        assertThat(source.getItem(0).is(Items.SHULKER_BOX)).isTrue();
        assertThat(dest.getItem(0).is(Items.STONE)).isTrue();
    }

    @Test
    void theEligibilityFilterLimitsWhatMoves() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 3), new ItemStack(Items.DIRT, 3));
        SimpleContainer dest = new SimpleContainer(4);

        Plan plan = TransferPlanner.plan(ContainerView.of(source), ContainerView.of(dest), stack -> stack.is(Items.DIRT));
        PlanCommitter.commit(plan);

        assertThat(source.getItem(0).getCount()).isEqualTo(3);
        assertThat(source.getItem(1).isEmpty()).isTrue();
    }

    @Test
    void aWriteTheDestinationDoesNotKeepRollsBackEverySlot() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 40));
        SimpleContainer dest = TestContainers.clamping(1, 10);

        Plan plan = TransferPlanner.plan(ContainerView.of(source), ContainerView.of(dest), stack -> true);
        PlanCommitter.Outcome outcome = PlanCommitter.commit(plan);

        assertThat(outcome).isEqualTo(PlanCommitter.Outcome.REJECTED);
        assertThat(source.getItem(0).getCount()).isEqualTo(40);
        assertThat(dest.getItem(0).isEmpty()).isTrue();
    }

    @Test
    void aPlanBuiltOnOutdatedSlotsIsRefused() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 40));
        SimpleContainer dest = new SimpleContainer(1);
        Plan plan = TransferPlanner.plan(ContainerView.of(source), ContainerView.of(dest), stack -> true);

        source.setItem(0, new ItemStack(Items.STONE, 5));

        assertThat(PlanCommitter.commit(plan)).isEqualTo(PlanCommitter.Outcome.STALE);
        assertThat(source.getItem(0).getCount()).isEqualTo(5);
        assertThat(dest.getItem(0).isEmpty()).isTrue();
    }

    @Test
    void randomTransfersConserveItemsAndRespectLimits() {
        List<Item> items = List.of(Items.STONE, Items.DIRT, Items.ENDER_PEARL, Items.DIAMOND_SWORD, Items.SNOWBALL,
            Items.SHULKER_BOX, Items.BREAD);
        Random random = new Random(26_3L);
        for (int round = 0; round < 300; round++) {
            SimpleContainer source = randomContainer(random, items, 36);
            SimpleContainer dest = random.nextBoolean()
                ? randomContainer(random, items, 27)
                : TestContainers.limited(9, 1 + random.nextInt(64));
            if (dest.getContainerSize() == 9) {
                fill(random, items, dest);
            }
            ItemTally before = TestContainers.tally(source, dest);

            Plan plan = TransferPlanner.plan(ContainerView.of(source), ContainerView.of(dest), stack -> random.nextInt(4) > 0);
            PlanCommitter.Outcome outcome = PlanCommitter.commit(plan);

            assertThat(outcome).isIn(PlanCommitter.Outcome.COMMITTED, PlanCommitter.Outcome.NOTHING);
            assertThat(TestContainers.tally(source, dest).sameAs(before)).isTrue();
            for (int i = 0; i < dest.getContainerSize(); i++) {
                ItemStack stack = dest.getItem(i);
                assertThat(stack.getCount()).isLessThanOrEqualTo(Math.min(dest.getMaxStackSize(stack), stack.getMaxStackSize()));
            }
        }
    }

    private static SimpleContainer randomContainer(Random random, List<Item> items, int size) {
        SimpleContainer container = new SimpleContainer(size);
        fill(random, items, container);
        return container;
    }

    private static void fill(Random random, List<Item> items, SimpleContainer container) {
        int limit = container.getMaxStackSize();
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (random.nextInt(3) == 0) {
                continue;
            }
            ItemStack stack = new ItemStack(items.get(random.nextInt(items.size())));
            if (random.nextInt(5) == 0) {
                stack.set(DataComponents.CUSTOM_NAME, Component.literal("v" + random.nextInt(2)));
            }
            stack.setCount(1 + random.nextInt(Math.min(limit, stack.getMaxStackSize())));
            container.setItem(i, stack);
        }
    }

    @Test
    void aWriteThatThrowsPutsEverySlotBack() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 40));
        SimpleContainer dest = new SimpleContainer(1) {
            @Override
            public void setItem(int slot, ItemStack stack) {
                if (!stack.isEmpty()) {
                    throw new IllegalStateException("modded container refused");
                }
                super.setItem(slot, stack);
            }
        };
        Plan plan = TransferPlanner.plan(ContainerView.of(source), ContainerView.of(dest), stack -> true);

        assertThrows(IllegalStateException.class, () -> PlanCommitter.commit(plan));

        assertThat(source.getItem(0).getCount()).isEqualTo(40);
        assertThat(dest.getItem(0).isEmpty()).isTrue();
    }

    @Test
    void aRejectedCommitNamesTheViewThatFailed() {
        SimpleContainer source = TestContainers.of(new ItemStack(Items.STONE, 40));
        SimpleContainer dest = TestContainers.clamping(1, 10);
        ContainerView destView = ContainerView.of(dest);
        Plan plan = TransferPlanner.plan(ContainerView.of(source), destView, stack -> true);

        PlanCommitter.Result result = PlanCommitter.commitDetailed(plan);

        assertThat(result.outcome()).isEqualTo(PlanCommitter.Outcome.REJECTED);
        assertThat(result.failedView()).isSameAs(destView);
        assertThat(result.failedView().describe()).isEqualTo(dest.getClass().getName());
    }
}
