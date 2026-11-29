package so.alaz.refiller;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import so.alaz.refiller.config.ServerPolicyManager;
import so.alaz.refiller.network.RefillerPayloads;
import so.alaz.refiller.server.RefillerServerNetworking;

public final class RefillerMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerPolicyManager.load();
        RefillerPayloads.register();
        RefillerServerNetworking.register();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> ServerPolicyManager.load());
    }
}
