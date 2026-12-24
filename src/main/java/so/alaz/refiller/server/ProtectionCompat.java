package so.alaz.refiller.server;

import eu.pb4.common.protection.api.CommonProtection;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import so.alaz.refiller.Refiller;
import so.alaz.refiller.metrics.ErrorReporter;

/**
 * Claim and protection mods that implement Common Protection API ({@code common-protection-api})
 * decide whether a player may interact with a block. Without that API installed this check allows
 * everything. If the installed API cannot be called, every container is refused.
 */
final class ProtectionCompat {
    private static final boolean PRESENT = FabricLoader.getInstance().isModLoaded("common-protection-api");
    private static volatile boolean broken;

    private ProtectionCompat() {
    }

    static boolean canInteract(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!PRESENT) {
            return true;
        }
        if (broken) {
            return false;
        }
        try {
            return Api.canInteract(player, level, pos);
        } catch (LinkageError e) {
            broken = true;
            ErrorReporter.report("compat:common-protection-api", e);
            Refiller.LOGGER.error("Common Protection API could not be called; nearby QuickStack is refused until restart", e);
            return false;
        }
    }

    private static final class Api {
        static boolean canInteract(ServerPlayer player, ServerLevel level, BlockPos pos) {
            return CommonProtection.canInteractBlock(level, pos, player.nameAndId(), player);
        }
    }
}
