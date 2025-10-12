package com.redkey.refiller.server;

import com.redkey.refiller.config.RefillerConfig;
import com.redkey.refiller.util.InvUtil;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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

        int containerCount = 0;
        int containersFound = 0;
        for (BlockPos pos : BlockPos.iterateOutwards(p, rx, ry, rx)) {
            BlockEntity be = world.getBlockEntity(pos);
            if (!(be instanceof Inventory inv)) continue;
            
            containersFound++;
            System.out.println("[Refiller] Found container #" + containersFound + " at " + pos + " (" + inv.getClass().getSimpleName() + ") with " + inv.size() + " slots");

            boolean moved = InvUtil.quickStackInto(player, inv, snap, cfg.allowEmptyDeposit, cfg.ignoreHotbar);
            if (moved) {
                containerCount++;
                System.out.println("[Refiller] ✓ Items moved into container #" + containersFound + " (total containers with items: " + containerCount + ")");
            } else {
                System.out.println("[Refiller] ✗ No items moved into container #" + containersFound + " (full or no matching items)");
            }
        }
        
        System.out.println("[Refiller] Summary: Found " + containersFound + " containers, moved items into " + containerCount + " of them");

        System.out.println("[Refiller] QuickStack complete. Sorted into " + containerCount + " container(s)");
        
        if (containerCount > 0 && cfg.playSound) {
            world.playSound(null, p, net.minecraft.sound.SoundEvents.BLOCK_CHEST_CLOSE, net.minecraft.sound.SoundCategory.PLAYERS, 0.6f, 1.0f);
        }
        if (containerCount > 0 && cfg.showToast && player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            sp.sendMessage(net.minecraft.text.Text.literal("QuickStack: sorted into " + containerCount + " container(s)"), true);
        }
        
        if (containerCount == 0) {
            System.out.println("[Refiller] No items moved - check if containers exist and contain matching items");
        }
    }

    public static void handlePlayerSort(PlayerEntity player) {
        System.out.println("[Refiller] handlePlayerSort called for player: " + player.getName().getString());
        var cfg = RefillerConfig.get();
        if (!cfg.enabled) {
            System.out.println("[Refiller] Mod is disabled in config");
            return;
        }

        var inv = player.getInventory();
        
        // Sort main inventory only (slots 9-35), ALWAYS ignore hotbar for sort button
        int startSlot = 9;
        int endSlot = 36; // Up to but not including slot 36 (armor starts at 36)
        
        System.out.println("[Refiller] Sorting player inventory from slot " + startSlot + " to " + (endSlot - 1));
        sortInventoryRange(inv, startSlot, endSlot);
        
        if (cfg.playSound && player.getEntityWorld() instanceof ServerWorld world) {
            world.playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_ITEM_PICKUP, 
                           net.minecraft.sound.SoundCategory.PLAYERS, 0.4f, 1.2f);
        }
        
        System.out.println("[Refiller] Player inventory sorted");
    }

    public static void handleContainerSort(PlayerEntity player) {
        System.out.println("[Refiller] handleContainerSort called for player: " + player.getName().getString());
        var cfg = RefillerConfig.get();
        if (!cfg.enabled) {
            System.out.println("[Refiller] Mod is disabled in config");
            return;
        }

        if (!(player instanceof ServerPlayerEntity serverPlayer)) {
            System.out.println("[Refiller] Player is not a ServerPlayerEntity");
            return;
        }

        ScreenHandler handler = serverPlayer.currentScreenHandler;
        if (handler == null || handler == serverPlayer.playerScreenHandler) {
            System.out.println("[Refiller] No container screen open");
            return;
        }

        // Find the container inventory (not player inventory slots)
        // Container slots are typically at the beginning of the screen handler
        List<Slot> containerSlots = new ArrayList<>();
        for (Slot slot : handler.slots) {
            if (slot.inventory != player.getInventory()) {
                containerSlots.add(slot);
            }
        }

        if (containerSlots.isEmpty()) {
            System.out.println("[Refiller] No container slots found");
            return;
        }

        // Get the container inventory
        Inventory containerInv = containerSlots.get(0).inventory;
        System.out.println("[Refiller] Sorting container with " + containerInv.size() + " slots");
        
        sortInventoryRange(containerInv, 0, containerInv.size());
        
        if (cfg.playSound && player.getEntityWorld() instanceof ServerWorld world) {
            world.playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_ITEM_PICKUP, 
                           net.minecraft.sound.SoundCategory.PLAYERS, 0.4f, 1.2f);
        }
        
        System.out.println("[Refiller] Container sorted");
    }

    private static void sortInventoryRange(Inventory inv, int startSlot, int endSlot) {
        var cfg = RefillerConfig.get();
        
        // Collect all items in the range
        List<ItemStack> items = new ArrayList<>();
        for (int i = startSlot; i < endSlot; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty()) {
                items.add(stack.copy());
            }
        }

        // First, COMPACT items of the same type together
        List<ItemStack> compacted = new ArrayList<>();
        for (ItemStack stack : items) {
            boolean merged = false;
            // Try to merge with existing compacted stacks
            for (ItemStack existing : compacted) {
                if (ItemStack.areItemsAndComponentsEqual(stack, existing)) {
                    int space = existing.getMaxCount() - existing.getCount();
                    int toAdd = Math.min(space, stack.getCount());
                    existing.increment(toAdd);
                    stack.decrement(toAdd);
                    
                    // If there's still remainder, continue to next iteration
                    if (stack.getCount() > 0) {
                        continue;
                    } else {
                        merged = true;
                        break;
                    }
                }
            }
            
            // If we couldn't fully merge, add the remaining stack
            if (!merged && !stack.isEmpty()) {
                compacted.add(stack.copy());
            }
        }

        // Sort compacted items based on sort mode
        switch (cfg.sortMode) {
            case NAME -> {
                // Sort by display name alphabetically
                compacted.sort(Comparator
                    .comparing((ItemStack s) -> s.getName().getString().toLowerCase())
                    .thenComparing((ItemStack s) -> -s.getCount()) // Descending count
                    .thenComparing((ItemStack s) -> s.getComponents().toString())
                );
            }
            case CATEGORY -> {
                // Sort by category (creative tab), then by name
                compacted.sort(Comparator
                    .comparing((ItemStack s) -> {
                        var item = s.getItem();
                        var group = item.getDefaultStack().getItem().getComponents().toString();
                        return group;
                    })
                    .thenComparing((ItemStack s) -> s.getName().getString().toLowerCase())
                    .thenComparing((ItemStack s) -> -s.getCount())
                );
            }
        }

        // Clear the range
        for (int i = startSlot; i < endSlot; i++) {
            inv.setStack(i, ItemStack.EMPTY);
        }

        // Place sorted and compacted items back
        int slotIndex = startSlot;
        for (ItemStack stack : compacted) {
            if (slotIndex >= endSlot) break;
            inv.setStack(slotIndex, stack.copy());
            slotIndex++;
        }

        inv.markDirty();
    }
}

