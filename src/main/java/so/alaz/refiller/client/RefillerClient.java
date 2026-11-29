package so.alaz.refiller.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.RefillerPayloads.ServerHello;

public final class RefillerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfigManager.load();
        Keybinds.register();
        ScreenIntegration.register();
        ClientPlayNetworking.registerGlobalReceiver(ServerHello.TYPE, (payload, context) ->
            context.client().execute(() -> ClientState.onHello(payload)));
        ClientPlayNetworking.registerGlobalReceiver(OperationResult.TYPE, (payload, context) ->
            context.client().execute(() -> ResultFeedback.show(payload)));
        ClientPlayConnectionEvents.INIT.register((handler, client) -> client.execute(ClientState::reset));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientState::reset));
    }
}
