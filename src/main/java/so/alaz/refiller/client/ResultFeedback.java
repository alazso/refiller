package so.alaz.refiller.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import so.alaz.refiller.config.ClientConfig;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.network.OperationType;
import so.alaz.refiller.network.RefillerPayloads.OperationResult;
import so.alaz.refiller.network.ResultStatus;

/** Shows a server result: a sound when items moved, and an action bar message. */
public final class ResultFeedback {
    private ResultFeedback() {
    }

    public static void show(OperationResult result) {
        Minecraft mc = Minecraft.getInstance();
        OperationType operation = result.operationType();
        ResultStatus status = result.resultStatus();
        if (mc.player == null || operation == null || status == null) {
            return;
        }
        ClientConfig cfg = ClientConfigManager.get();
        if (status == ResultStatus.SUCCESS && cfg.playSound) {
            mc.getSoundManager().play(operation == OperationType.QUICKSTACK
                ? uiSound(SoundEvents.CHEST_CLOSE, 1.0f, 0.6f)
                : uiSound(SoundEvents.ITEM_PICKUP, 1.2f, 0.4f));
        }
        Component message = message(operation, status, result);
        if (message != null && cfg.showToast) {
            mc.player.sendOverlayMessage(message);
        }
    }

    private static SimpleSoundInstance uiSound(SoundEvent sound, float pitch, float volume) {
        //? if >=26.4 {
        /*return SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), pitch, volume);
        *///?} else {
        return SimpleSoundInstance.forUI(sound, pitch, volume);
        //?}
    }

    private static Component message(OperationType operation, ResultStatus status, OperationResult result) {
        if (operation == OperationType.QUICKSTACK) {
            return switch (status) {
                case SUCCESS -> Component.translatable("refiller.result.quickstack.success", result.itemsMoved(), result.containers());
                case NOTHING_TO_DO -> Component.translatable("refiller.result.quickstack.nothing_to_do");
                default -> Component.translatable(status.translationKey());
            };
        }
        return switch (status) {
            case SUCCESS, NOTHING_TO_DO -> null;
            default -> Component.translatable(status.translationKey());
        };
    }
}
