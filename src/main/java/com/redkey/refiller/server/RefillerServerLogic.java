package com.redkey.refiller.server;

import com.redkey.refiller.config.RefillerConfig;
import com.redkey.refiller.util.InvUtil;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public class RefillerServerLogic {

    public static void handleQuickStack(PlayerEntity player) {
        System.out.println("[Refiller] handleQuickStack called for player: " + player.getName().getString());
        if (!(player.getEntityWorld() instanceof ServerWorld world)) {
            System.out.println("[Refiller] Player not in ServerWorld, aborting");
            return;
        }
        var cfg = RefillerConfig.get();
        if (!cfg.enabled) {
            System.out.println("[Refiller] Mod is disabled in config");
            return;
        }

        // Iterate nearby block entities in a cube
        BlockPos p = player.getBlockPos();
        System.out.println("[Refiller] Searching for containers around " + p);
        int rx = Math.max(1, cfg.range);
        int ry = Math.max(1, cfg.rangeY);
        System.out.println("[Refiller] Search range: " + rx + " horizontal, " + ry + " vertical");

        // Snapshot player inventory counts
        var snap = InvUtil.snapshotPlayerStacks(player, cfg.ignoreHotbar);
        System.out.println("[Refiller] Player has " + snap.size() + " different item types in inventory (ignoreHotbar=" + cfg.ignoreHotbar + ")");
        snap.forEach((key, count) -> System.out.println("  - " + key.item + " x" + count));

        int movedTypes = 0;
        int containersFound = 0;
        for (BlockPos pos : BlockPos.iterateOutwards(p, rx, ry, rx)) {
            BlockEntity be = world.getBlockEntity(pos);
            if (!(be instanceof Inventory inv)) continue;
            
            containersFound++;
            System.out.println("[Refiller] Found container at " + pos + " (" + inv.getClass().getSimpleName() + ") with " + inv.size() + " slots");

            boolean moved = InvUtil.quickStackInto(player, inv, snap, cfg.allowEmptyDeposit, cfg.ignoreHotbar);
            if (moved) movedTypes++;
        }
        
        System.out.println("[Refiller] Total containers found: " + containersFound);

        System.out.println("[Refiller] QuickStack complete. Moved into " + movedTypes + " container(s)");
        
        if (movedTypes > 0 && cfg.playSound) {
            world.playSound(null, p, net.minecraft.sound.SoundEvents.BLOCK_CHEST_CLOSE, net.minecraft.sound.SoundCategory.PLAYERS, 0.6f, 1.0f);
        }
        if (movedTypes > 0 && cfg.showToast && player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            sp.sendMessage(net.minecraft.text.Text.literal("QuickStack: moved into " + movedTypes + " container(s)."), true);
        }
        
        if (movedTypes == 0) {
            System.out.println("[Refiller] No items moved - check if containers exist and contain matching items");
        }
    }
}

