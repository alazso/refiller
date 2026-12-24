package so.alaz.refiller.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.config.SortMode;
import so.alaz.refiller.core.ContainerView;
import so.alaz.refiller.core.PlanCommitter;
import so.alaz.refiller.core.SlotListView;
import so.alaz.refiller.core.SortOrder;
import so.alaz.refiller.core.SortPlanner;
import so.alaz.refiller.core.StorageView;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;
import so.alaz.refiller.network.ResultStatus;
import so.alaz.refiller.network.SortTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * Sorting. The request must name the menu the player has open and the cursor must be empty. The
 * player's main inventory (slots 9 to 35) may always be sorted; a container may be sorted only
 * through an open chest or shulker box menu of exactly the vanilla class.
 */
public final class SortService {
    private SortService() {
    }

    public static OperationResult run(ServerPlayer player, SortRequest request, ServerPolicy policy) {
        if (!policy.enabled()) {
            return result(ResultStatus.DISABLED, 0);
        }
        SortMode mode = SortMode.byId(request.sortMode());
        SortTarget target = SortTarget.byId(request.target());
        if (mode == null || target == null) {
            return result(ResultStatus.MALFORMED, 0);
        }
        if (player.isSpectator() || !player.isAlive()) {
            return result(ResultStatus.DENIED, 0);
        }
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != request.containerId()) {
            return result(ResultStatus.STALE, 0);
        }
        if (!menu.getCarried().isEmpty()) {
            return result(ResultStatus.DENIED, 0);
        }

        StorageView containerView = null;
        if (target.includesContainer()) {
            if (menu.getClass() != ChestMenu.class && menu.getClass() != ShulkerBoxMenu.class) {
                return result(ResultStatus.UNSUPPORTED, 0);
            }
            if (!menu.stillValid(player)) {
                return result(ResultStatus.DENIED, 0);
            }
            containerView = containerSlots(player, menu);
            if (containerView == null) {
                return result(ResultStatus.UNSUPPORTED, 0);
            }
        }

        List<SortPlanner.Result> plans = new ArrayList<>();
        if (containerView != null) {
            plans.add(SortPlanner.plan(containerView, SortOrder.of(mode)));
        }
        if (target.includesPlayer()) {
            plans.add(SortPlanner.plan(ContainerView.playerMain(player.getInventory()), SortOrder.of(mode)));
        }
        for (SortPlanner.Result plan : plans) {
            if (plan.refusal() != SortPlanner.Refusal.NONE) {
                return result(ResultStatus.UNSUPPORTED, 0);
            }
        }

        int moved = 0;
        boolean failed = false;
        for (SortPlanner.Result plan : plans) {
            PlanCommitter.Result committed = PlanCommitter.commitDetailed(plan.plan());
            CommitFailures.report("sort", committed);
            PlanCommitter.Outcome outcome = committed.outcome();
            if (outcome == PlanCommitter.Outcome.COMMITTED) {
                moved += plan.plan().moved();
            } else if (outcome != PlanCommitter.Outcome.NOTHING) {
                failed = true;
            }
        }
        menu.broadcastChanges();
        if (failed) {
            return result(ResultStatus.FAILED, moved);
        }
        return result(moved > 0 ? ResultStatus.SUCCESS : ResultStatus.NOTHING_TO_DO, moved);
    }

    private static StorageView containerSlots(ServerPlayer player, AbstractContainerMenu menu) {
        Container container = null;
        List<Slot> slots = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory()) {
                continue;
            }
            if (container == null) {
                container = slot.container;
            } else if (slot.container != container) {
                return null;
            }
            slots.add(slot);
        }
        return slots.isEmpty() ? null : new SlotListView(slots, player);
    }

    private static OperationResult result(ResultStatus status, int moved) {
        return OperationResult.of(OperationType.SORT, status, moved, 0);
    }
}
