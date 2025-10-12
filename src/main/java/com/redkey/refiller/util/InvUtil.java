package com.redkey.refiller.util;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;

public class InvUtil {

    public static class StackKey {
        public final net.minecraft.item.Item item;
        public final net.minecraft.component.ComponentMap components;
        public StackKey(ItemStack s) {
            this.item = s.getItem();
            this.components = s.getComponents();
        }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StackKey sk)) return false;
            if (item != sk.item) return false;
            return components.equals(sk.components);
        }
        @Override public int hashCode() { return 31 * item.hashCode() + components.hashCode(); }
    }

    /** Snapshot counts of player inventory items (optionally excluding hotbar) */
    public static Map<StackKey, Integer> snapshotPlayerStacks(PlayerEntity p, boolean ignoreHotbar) {
        Map<StackKey, Integer> counts = new HashMap<>();
        var inv = p.getInventory();
        int start = ignoreHotbar ? 9 : 0;
        
        System.out.println("    [Refiller SERVER] === SNAPSHOTTING INVENTORY ===");
        System.out.println("    [Refiller SERVER] Total slots: " + inv.size() + ", Starting at slot: " + start + " (ignoreHotbar=" + ignoreHotbar + ")");
        
        for (int i = start; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) continue;
            var key = new StackKey(s);
            counts.put(key, counts.getOrDefault(key, 0) + s.getCount());
            System.out.println("    [Refiller SERVER] Slot " + i + ": " + s.getItem() + " x" + s.getCount() + " (components: " + s.getComponents() + ")");
        }
        
        System.out.println("    [Refiller SERVER] === END SNAPSHOT === Total unique items: " + counts.size());
        return counts;
    }

    /** Move matching items from player to container; obey allowEmpty (only deposit into chests that already contain the item) */
    public static boolean quickStackInto(PlayerEntity p, Inventory chest, Map<StackKey, Integer> playerCounts, boolean allowEmpty, boolean ignoreHotbar) {
        boolean movedAnything = false;

        // Pre-scan chest contents to know which keys are allowed if allowEmpty=false
        java.util.Set<StackKey> allowed = new java.util.HashSet<>();
        if (!allowEmpty) {
            System.out.println("    [Refiller] Scanning chest for existing items (allowEmpty=false)...");
            for (int i = 0; i < chest.size(); i++) {
                ItemStack s = chest.getStack(i);
                if (s.isEmpty()) continue;
                var key = new StackKey(s);
                allowed.add(key);
                System.out.println("      - Chest has: " + s.getItem() + " x" + s.getCount());
            }
            System.out.println("    [Refiller] Chest allows " + allowed.size() + " different item types");
        }

        var inv = p.getInventory();
        int startSlot = ignoreHotbar ? 9 : 0;
        System.out.println("    [Refiller] Attempting to move items from player inventory (starting at slot " + startSlot + ", ignoreHotbar=" + ignoreHotbar + ")...");
        for (int i = startSlot; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) continue;

            var key = new StackKey(s);
            System.out.println("      [Refiller] Checking slot " + i + ": " + s.getItem() + " x" + s.getCount());
            
            if (!playerCounts.containsKey(key)) {
                System.out.println("        -> Not in snapshot (should not happen)");
                continue;
            }
            
            if (!allowEmpty && !allowed.contains(key)) {
                System.out.println("        -> Chest doesn't contain this item (allowEmpty=false)");
                continue;
            }
            
            System.out.println("        -> Item is eligible for transfer");

            // Try merge into existing stacks first
            int remaining = s.getCount();
            for (int c = 0; c < chest.size() && remaining > 0; c++) {
                ItemStack dst = chest.getStack(c);
                if (dst.isEmpty()) continue;
                if (!ItemStack.areItemsAndComponentsEqual(s, dst)) continue;

                int addable = Math.min(dst.getMaxCount() - dst.getCount(), remaining);
                if (addable > 0) {
                    dst.increment(addable);
                    remaining -= addable;
                    movedAnything = true;
                }
            }

            // Fill empty slots if still remaining and (allowEmpty || chest already contained the item)
            if (remaining > 0 && (allowEmpty || allowed.contains(key))) {
                for (int c = 0; c < chest.size() && remaining > 0; c++) {
                    ItemStack dst = chest.getStack(c);
                    if (!dst.isEmpty()) continue;
                    int take = Math.min(s.getMaxCount(), remaining);
                    ItemStack moved = s.copy();
                    moved.setCount(take);
                    chest.setStack(c, moved);
                    remaining -= take;
                    movedAnything = true;
                }
            }

            // Update player slot
            int moved = s.getCount() - remaining;
            if (moved > 0) {
                if (remaining <= 0) inv.setStack(i, ItemStack.EMPTY);
                else {
                    s.setCount(remaining);
                    inv.setStack(i, s);
                }
            }
        }

        if (movedAnything) chest.markDirty();
        return movedAnything;
    }
}

