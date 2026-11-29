package so.alaz.refiller.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import so.alaz.refiller.config.ClientConfig;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;
import so.alaz.refiller.network.SortTarget;

public final class ClientActions {
    private ClientActions() {
    }

    public static void quickStack() {
        ClientConfig cfg = ClientConfigManager.get();
        if (!cfg.enabled || !requireServer()) {
            return;
        }
        ClientPlayNetworking.send(new QuickStackRequest(cfg.range, cfg.rangeY, !cfg.ignoreHotbar, cfg.depositPolicy.ordinal()));
    }

    public static void sort(SortTarget target) {
        ClientConfig cfg = ClientConfigManager.get();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.enabled || mc.player == null || !requireServer()) {
            return;
        }
        ClientPlayNetworking.send(new SortRequest(mc.player.containerMenu.containerId, target.ordinal(), cfg.sortMode.ordinal()));
    }

    private static boolean requireServer() {
        if (ClientState.serverSupported()) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendOverlayMessage(Component.translatable("refiller.message.server_missing"));
        }
        return false;
    }
}
