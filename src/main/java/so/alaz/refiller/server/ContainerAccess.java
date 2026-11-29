package so.alaz.refiller.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import so.alaz.refiller.mixin.ShulkerBoxBlockInvoker;

/**
 * Decides whether a player may deposit into a nearby block container. Only chests (including trapped
 * and copper chests), barrels and shulker boxes are supported; every other block entity is refused.
 * A container is refused when it is locked, still holds an unrolled loot table, is blocked from
 * opening, lies where the player may not interact (spawn protection, outside the world border), or
 * a claim mod denies interaction through Common Protection API.
 */
public final class ContainerAccess {
    private ContainerAccess() {
    }

    public static boolean isSupported(BlockEntity blockEntity) {
        return blockEntity instanceof ChestBlockEntity
            || blockEntity instanceof BarrelBlockEntity
            || blockEntity instanceof ShulkerBoxBlockEntity;
    }

    public static boolean canDeposit(ServerPlayer player, ServerLevel level, BlockEntity blockEntity) {
        if (!isSupported(blockEntity) || blockEntity.isRemoved() || blockEntity.getLevel() != level) {
            return false;
        }
        BlockPos pos = blockEntity.getBlockPos();
        if (!level.isLoaded(pos) || !level.mayInteract(player, pos) || !ProtectionCompat.canInteract(player, level, pos)) {
            return false;
        }
        if (blockEntity instanceof BaseContainerBlockEntity container && container.isLocked()) {
            return false;
        }
        if (blockEntity instanceof RandomizableContainer loot && loot.getLootTable() != null) {
            return false;
        }
        if (blockEntity instanceof ChestBlockEntity) {
            return !ChestBlock.isChestBlockedAt(level, pos);
        }
        if (blockEntity instanceof ShulkerBoxBlockEntity shulker) {
            return ShulkerBoxBlockInvoker.refiller$canOpen(blockEntity.getBlockState(), level, pos, shulker);
        }
        return true;
    }
}
