package so.alaz.refiller.server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import so.alaz.refiller.config.ServerPolicy;
import so.alaz.refiller.config.ServerPolicyManager;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.RefillerPayloads.ServerHello;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;
import so.alaz.refiller.network.ResultStatus;

import java.util.function.Function;

public final class RefillerServerNetworking {
    private static final RequestLimiter LIMITER = new RequestLimiter();

    private RefillerServerNetworking() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(QuickStackRequest.TYPE, (payload, context) ->
            onServerThread(context.server(), context.player(), OperationType.QUICKSTACK,
                policy -> QuickStackService.run(context.player(), payload, policy)));
        ServerPlayNetworking.registerGlobalReceiver(SortRequest.TYPE, (payload, context) ->
            onServerThread(context.server(), context.player(), OperationType.SORT,
                policy -> SortService.run(context.player(), payload, policy)));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.player, ServerHello.TYPE)) {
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
                result = action.apply(policy);
            }
            if (ServerPlayNetworking.canSend(player, OperationResult.TYPE)) {
                ServerPlayNetworking.send(player, result);
            }
        });
    }
}
