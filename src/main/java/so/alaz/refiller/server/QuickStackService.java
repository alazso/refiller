package so.alaz.refiller.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.config.DepositPolicy;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.core.ContainerView;
import so.alaz.refiller.core.Plan;
import so.alaz.refiller.core.PlanCommitter;
import so.alaz.refiller.core.StorageView;
import so.alaz.refiller.core.TransferPlanner;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.ResultStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Nearby QuickStack. Runs on the server thread: discovery, planning and each container's commit
 * happen in one call, so no other game logic changes the inventories in between. Each container is
 * committed on its own; a container whose commit fails is left as it was and the rest continue.
 */
public final class QuickStackService {
    private QuickStackService() {
    }

    public static OperationResult run(ServerPlayer player, QuickStackRequest request, ServerPolicy policy) {
        if (!policy.enabled()) {
            return result(ResultStatus.DISABLED, 0, 0);
        }
        DepositPolicy depositPolicy = DepositPolicy.byId(request.depositPolicy());
        if (depositPolicy == null) {
            return result(ResultStatus.MALFORMED, 0, 0);
        }
        if (player.isSpectator() || !player.isAlive()) {
            return result(ResultStatus.DENIED, 0, 0);
        }
        if (depositPolicy == DepositPolicy.MATCHING_OR_EMPTY_CONTAINER && !policy.allowEmptyContainerDeposit()) {
            depositPolicy = DepositPolicy.MATCHING_ONLY;
        }
        int rangeH = clamp(request.rangeH(), 1, policy.maxHorizontalRange());
        int rangeV = clamp(request.rangeV(), 1, policy.maxVerticalRange());

        StorageView source = ContainerView.playerStorage(player.getInventory(), request.includeHotbar());
        if (source.isEmpty()) {
            return result(ResultStatus.NOTHING_TO_DO, 0, 0);
        }
        List<ContainerDiscovery.Found> found = ContainerDiscovery.find(player, rangeH, rangeV, policy.maxContainersPerOperation());

        int moved = 0;
        int containers = 0;
        int failures = 0;
        List<ContainerView> empty = new ArrayList<>();
        for (ContainerDiscovery.Found target : found) {
            ContainerView dest = target.view();
            if (dest.isEmpty()) {
                empty.add(dest);
                continue;
            }
            List<ItemStack> kinds = kinds(dest);
            Plan plan = TransferPlanner.plan(source, dest, stack -> containsKind(kinds, stack));
            switch (commit(plan)) {
                case COMMITTED -> {
                    moved += plan.moved();
                    containers++;
                }
                case NOTHING -> {
                }
                default -> failures++;
            }
            if (source.isEmpty()) {
                break;
            }
        }
        if (depositPolicy == DepositPolicy.MATCHING_OR_EMPTY_CONTAINER) {
            for (ContainerView dest : empty) {
                if (source.isEmpty()) {
                    break;
                }
                for (ItemStack kind : kinds(source)) {
                    Plan plan = TransferPlanner.plan(source, dest, stack -> ItemStack.isSameItemSameComponents(stack, kind));
                    PlanCommitter.Outcome outcome = commit(plan);
                    if (outcome == PlanCommitter.Outcome.COMMITTED) {
                        moved += plan.moved();
                        containers++;
                        break;
                    }
                    if (outcome != PlanCommitter.Outcome.NOTHING) {
                        failures++;
                        break;
                    }
                }
            }
        }

        if (moved > 0) {
            player.containerMenu.broadcastChanges();
            if (player.containerMenu != player.inventoryMenu) {
                player.inventoryMenu.broadcastChanges();
            }
        }
        if (failures > 0) {
            Refiller.LOGGER.debug("QuickStack for {} left {} container(s) unchanged after a refused commit",
                player.getGameProfile().name(), failures);
        }
        if (moved > 0) {
            return result(ResultStatus.SUCCESS, moved, containers);
        }
        return result(failures > 0 ? ResultStatus.FAILED : ResultStatus.NOTHING_TO_DO, 0, 0);
    }

    private static PlanCommitter.Outcome commit(Plan plan) {
        PlanCommitter.Result result = PlanCommitter.commitDetailed(plan);
        CommitFailures.report("quickstack", result);
        return result.outcome();
    }

    private static List<ItemStack> kinds(StorageView view) {
        List<ItemStack> kinds = new ArrayList<>();
        for (int i = 0; i < view.size(); i++) {
            ItemStack stack = view.get(i);
            if (!stack.isEmpty() && !containsKind(kinds, stack)) {
                kinds.add(stack.copyWithCount(1));
            }
        }
        return kinds;
    }

    private static boolean containsKind(List<ItemStack> kinds, ItemStack stack) {
        for (ItemStack kind : kinds) {
            if (ItemStack.isSameItemSameComponents(kind, stack)) {
                return true;
            }
        }
        return false;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static OperationResult result(ResultStatus status, int moved, int containers) {
        return OperationResult.of(OperationType.QUICKSTACK, status, moved, containers);
    }
}
