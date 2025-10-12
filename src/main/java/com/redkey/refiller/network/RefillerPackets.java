package com.redkey.refiller.network;

import com.redkey.refiller.RefillerMod;
import com.redkey.refiller.server.RefillerServerLogic;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public class RefillerPackets {
    
    public record QuickStackPayload() implements CustomPayload {
        public static final Id<QuickStackPayload> ID = new Id<>(RefillerMod.id("quickstack_c2s"));
        public static final PacketCodec<PacketByteBuf, QuickStackPayload> CODEC = PacketCodec.unit(new QuickStackPayload());
        
        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record PlayerSortPayload() implements CustomPayload {
        public static final Id<PlayerSortPayload> ID = new Id<>(RefillerMod.id("player_sort_c2s"));
        public static final PacketCodec<PacketByteBuf, PlayerSortPayload> CODEC = PacketCodec.unit(new PlayerSortPayload());
        
        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record ContainerSortPayload() implements CustomPayload {
        public static final Id<ContainerSortPayload> ID = new Id<>(RefillerMod.id("container_sort_c2s"));
        public static final PacketCodec<PacketByteBuf, ContainerSortPayload> CODEC = PacketCodec.unit(new ContainerSortPayload());
        
        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void registerServer() {
        PayloadTypeRegistry.playC2S().register(QuickStackPayload.ID, QuickStackPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PlayerSortPayload.ID, PlayerSortPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ContainerSortPayload.ID, ContainerSortPayload.CODEC);
        
        ServerPlayNetworking.registerGlobalReceiver(QuickStackPayload.ID, (payload, context) -> {
            context.server().execute(() -> RefillerServerLogic.handleQuickStack(context.player()));
        });
        
        ServerPlayNetworking.registerGlobalReceiver(PlayerSortPayload.ID, (payload, context) -> {
            context.server().execute(() -> RefillerServerLogic.handlePlayerSort(context.player()));
        });
        
        ServerPlayNetworking.registerGlobalReceiver(ContainerSortPayload.ID, (payload, context) -> {
            context.server().execute(() -> RefillerServerLogic.handleContainerSort(context.player()));
        });
    }

    public static void registerClient() {
        // no S2C needed for MVP
    }

    public static void sendQuickStackRequest() {
        System.out.println("[Refiller] sendQuickStackRequest called");
        
        // Debug: Dump client-side inventory contents
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc != null && mc.player != null) {
            System.out.println("[Refiller CLIENT] === INVENTORY DUMP ===");
            var inv = mc.player.getInventory();
            System.out.println("[Refiller CLIENT] Total slots: " + inv.size());
            
            System.out.println("[Refiller CLIENT] Hotbar (slots 0-8):");
            for (int i = 0; i < 9; i++) {
                var stack = inv.getStack(i);
                if (!stack.isEmpty()) {
                    System.out.println("  Slot " + i + ": " + stack.getItem() + " x" + stack.getCount());
                }
            }
            
            System.out.println("[Refiller CLIENT] Main Inventory (slots 9-35):");
            for (int i = 9; i < 36; i++) {
                var stack = inv.getStack(i);
                if (!stack.isEmpty()) {
                    System.out.println("  Slot " + i + ": " + stack.getItem() + " x" + stack.getCount());
                }
            }
            
            System.out.println("[Refiller CLIENT] Armor (slots 36-39):");
            for (int i = 36; i < 40; i++) {
                var stack = inv.getStack(i);
                if (!stack.isEmpty()) {
                    System.out.println("  Slot " + i + ": " + stack.getItem() + " x" + stack.getCount());
                }
            }
            
            System.out.println("[Refiller CLIENT] Offhand (slot 40):");
            var offhand = inv.getStack(40);
            if (!offhand.isEmpty()) {
                System.out.println("  Slot 40: " + offhand.getItem() + " x" + offhand.getCount());
            }
            
            System.out.println("[Refiller CLIENT] === END INVENTORY DUMP ===");
        }
        
        if (ClientPlayNetworking.canSend(QuickStackPayload.ID)) {
            System.out.println("[Refiller CLIENT] Sending QuickStack packet to server");
            ClientPlayNetworking.send(new QuickStackPayload());
        } else {
            // Fallback: if a HandledScreen is open, we can simulate sorting into the open container only — keep MVP simple, no-op here.
            // (Optional) Show toast: server doesn't support full Refiller.
            System.out.println("[Refiller CLIENT] Cannot send packet - server doesn't support Refiller");
            if (mc != null && mc.player != null) {
                mc.player.sendMessage(net.minecraft.text.Text.literal("Refiller: Server support not detected (limited functionality)."), true);
            }
        }
    }

    public static void sendPlayerSortRequest() {
        System.out.println("[Refiller] sendPlayerSortRequest called");
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        
        if (ClientPlayNetworking.canSend(PlayerSortPayload.ID)) {
            System.out.println("[Refiller CLIENT] Sending PlayerSort packet to server");
            ClientPlayNetworking.send(new PlayerSortPayload());
        } else {
            System.out.println("[Refiller CLIENT] Cannot send packet - server doesn't support Refiller");
            if (mc != null && mc.player != null) {
                mc.player.sendMessage(net.minecraft.text.Text.literal("Refiller: Server support not detected."), true);
            }
        }
    }

    public static void sendContainerSortRequest() {
        System.out.println("[Refiller] sendContainerSortRequest called");
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        
        if (ClientPlayNetworking.canSend(ContainerSortPayload.ID)) {
            System.out.println("[Refiller CLIENT] Sending ContainerSort packet to server");
            ClientPlayNetworking.send(new ContainerSortPayload());
        } else {
            System.out.println("[Refiller CLIENT] Cannot send packet - server doesn't support Refiller");
            if (mc != null && mc.player != null) {
                mc.player.sendMessage(net.minecraft.text.Text.literal("Refiller: Server support not detected."), true);
            }
        }
    }
}

