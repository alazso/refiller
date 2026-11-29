package so.alaz.refiller.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import so.alaz.refiller.network.RefillerPayloads;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.RefillerPayloads.ServerHello;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;

/** What the connected server announced. Read and written on the client thread. */
public final class ClientState {
    private static ServerHello hello;

    private ClientState() {
    }

    public static void onHello(ServerHello received) {
        hello = received;
    }

    public static void reset() {
        hello = null;
    }

    public static ServerHello hello() {
        return hello;
    }

    /** Whether the server runs Refiller with this protocol and accepts requests. */
    public static boolean serverSupported() {
        return hello != null && hello.protocol() == RefillerPayloads.PROTOCOL
            && ClientPlayNetworking.canSend(QuickStackRequest.TYPE) && ClientPlayNetworking.canSend(SortRequest.TYPE);
    }
}
