package so.alaz.refiller.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import so.alaz.refiller.config.ClientConfig;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.metrics.RefillerMetrics;
import so.alaz.refiller.metrics.RefillerMetrics.QuickStackTrigger;
import so.alaz.refiller.metrics.RefillerMetrics.SortTrigger;
import so.alaz.refiller.network.RefillerPayloads.QuickStackRequest;
import so.alaz.refiller.network.RefillerPayloads.SortRequest;
import so.alaz.refiller.network.SortTarget;

public final class ClientActions {
    private ClientActions() {
    }

    public static void quickStack(QuickStackTrigger trigger) {
        ClientConfig cfg = ClientConfigManager.get();
        if (!cfg.enabled || !requireServer()) {
            return;
        }
        RefillerMetrics.quickStackSent(trigger);
        ClientPlayNetworking.send(new QuickStackRequest(cfg.range, cfg.rangeY, !cfg.ignoreHotbar, cfg.depositPolicy.ordinal()));
    }

    public static void sort(SortTarget target, SortTrigger trigger) {
        ClientConfig cfg = ClientConfigManager.get();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.enabled || mc.player == null || !requireServer()) {
            return;
        }
        RefillerMetrics.sortSent(trigger);
        ClientPlayNetworking.send(new SortRequest(mc.player.containerMenu.containerId, target.ordinal(), cfg.sortMode.ordinal()));
    }

    private static boolean requireServer() {
        if (ClientState.serverSupported()) {
            return true;
        }
        RefillerMetrics.serverMissing();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendOverlayMessage(Component.translatable("refiller.message.server_missing"));
        }
        return false;
    }
}
