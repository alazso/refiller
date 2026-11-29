package so.alaz.refiller.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import so.alaz.refiller.core.ContainerView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Finds the containers a player may deposit into, nearest first. Only chunks that are already loaded
 * are read, so discovery never loads or generates a chunk. A double chest is returned once, as its
 * combined inventory, and only when both halves pass {@link ContainerAccess}.
 */
public final class ContainerDiscovery {
    public record Found(BlockPos pos, ContainerView view) {
    }

    private ContainerDiscovery() {
    }

    public static List<Found> find(ServerPlayer player, int rangeH, int rangeV, int maxContainers) {
        ServerLevel level = player.level();
        BlockPos center = player.blockPosition();
        int minX = center.getX() - rangeH;
        int maxX = center.getX() + rangeH;
        int minY = center.getY() - rangeV;
        int maxY = center.getY() + rangeV;
        int minZ = center.getZ() - rangeH;
        int maxZ = center.getZ() + rangeH;

        List<BlockEntity> candidates = new ArrayList<>();
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    BlockPos pos = blockEntity.getBlockPos();
                    if (pos.getX() >= minX && pos.getX() <= maxX && pos.getY() >= minY && pos.getY() <= maxY
                        && pos.getZ() >= minZ && pos.getZ() <= maxZ && ContainerAccess.isSupported(blockEntity)) {
                        candidates.add(blockEntity);
                    }
                }
            }
        }
        candidates.sort(Comparator
            .comparingDouble((BlockEntity be) -> be.getBlockPos().distSqr(center))
            .thenComparing(BlockEntity::getBlockPos));

        List<Found> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (BlockEntity blockEntity : candidates) {
            if (found.size() >= maxContainers) {
                break;
            }
            BlockPos pos = blockEntity.getBlockPos();
            if (!seen.add(pos)) {
                continue;
            }
            Container container = open(player, level, blockEntity, seen);
            if (container != null) {
                Predicate<ItemStack> rule = blockEntity instanceof ShulkerBoxBlockEntity
                    ? stack -> stack.getItem().canFitInsideContainerItems()
                    : stack -> true;
                found.add(new Found(pos, ContainerView.of(container).withRule(rule)));
            }
        }
        return found;
    }

    private static Container open(ServerPlayer player, ServerLevel level, BlockEntity blockEntity, Set<BlockPos> seen) {
        if (!ContainerAccess.canDeposit(player, level, blockEntity)) {
            return null;
        }
        if (!(blockEntity instanceof ChestBlockEntity)) {
            return (Container) blockEntity;
        }
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof ChestBlock chestBlock)) {
            return null;
        }
        if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos other = ChestBlock.getConnectedBlockPos(blockEntity.getBlockPos(), state);
            seen.add(other);
            if (!level.isLoaded(other)) {
                return null;
            }
            BlockEntity otherEntity = level.getBlockEntity(other);
            if (!(otherEntity instanceof ChestBlockEntity) || !ContainerAccess.canDeposit(player, level, otherEntity)) {
                return null;
            }
        }
        return ChestBlock.getContainer(chestBlock, state, level, blockEntity.getBlockPos(), false);
    }
}
