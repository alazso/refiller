package so.alaz.refiller.server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.config.ServerPolicyManager;
import so.alaz.refiller.metrics.ErrorReporter;
import so.alaz.refiller.metrics.RefillerMetrics;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.RefillerPayloads.ServerHello;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;
import so.alaz.refiller.network.ResultStatus;

import java.util.Locale;
import java.util.function.Function;

public final class RefillerServerNetworking {
    private static final RequestLimiter LIMITER = new RequestLimiter();

    private RefillerServerNetworking() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(QuickStackRequest.TYPE, (payload, context) ->
            onServerThread(context.server(), context.player(), OperationType.QUICKSTACK, policy -> {
                OperationResult result = QuickStackService.run(context.player(), payload, policy);
                RefillerMetrics.quickStackCompleted(payload.depositPolicy(), result.resultStatus());
                return result;
            }));
        ServerPlayNetworking.registerGlobalReceiver(SortRequest.TYPE, (payload, context) ->
            onServerThread(context.server(), context.player(), OperationType.SORT, policy -> {
                OperationResult result = SortService.run(context.player(), payload, policy);
                RefillerMetrics.sortCompleted(payload.sortMode(), payload.target(), result.resultStatus());
                return result;
            }));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            boolean withRefiller = ServerPlayNetworking.canSend(handler.player, ServerHello.TYPE);
            RefillerMetrics.playerJoined(withRefiller);
            if (withRefiller) {
                ServerPolicy policy = ServerPolicyManager.get();
                sender.sendPacket(new ServerHello(RefillerPayloads.PROTOCOL, policy.enabled(),
                    policy.maxHorizontalRange(), policy.maxVerticalRange(), policy.allowEmptyContainerDeposit()));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            server.execute(() -> LIMITER.forget(handler.player.getUUID())));
    }

    private static void onServerThread(MinecraftServer server, ServerPlayer player, OperationType operation,
                                       Function<ServerPolicy, OperationResult> action) {
        server.execute(() -> {
            if (player.isRemoved()) {
                return;
            }
            ServerPolicy policy = ServerPolicyManager.get();
            OperationResult result;
            if (!LIMITER.tryAcquire(player.getUUID(), operation, server.getTickCount(),
                policy.requestCooldownTicks(), policy.maxOperationsPerTick())) {
                result = OperationResult.of(operation, ResultStatus.RATE_LIMITED);
            } else {
                result = runGuarded(player, operation, policy, action);
            }
            RefillerMetrics.operationCompleted(result);
            if (ServerPlayNetworking.canSend(player, OperationResult.TYPE)) {
                ServerPlayNetworking.send(player, result);
            }
        });
    }

    /**
     * Runs an operation. A failure inside it is logged and reported, the player's open menus are
     * resynchronised, because containers committed before the failure stay changed, and the player
     * gets the failure message.
     */
    private static OperationResult runGuarded(ServerPlayer player, OperationType operation, ServerPolicy policy,
                                              Function<ServerPolicy, OperationResult> action) {
        try {
            return action.apply(policy);
        } catch (RuntimeException failure) {
            String name = operation.name().toLowerCase(Locale.ROOT);
            Refiller.LOGGER.error("Refiller {} failed", name, failure);
            ErrorReporter.report("operation:" + name, failure);
            player.containerMenu.broadcastChanges();
            if (player.containerMenu != player.inventoryMenu) {
                player.inventoryMenu.broadcastChanges();
            }
            return OperationResult.of(operation, ResultStatus.FAILED);
        }
    }
}
