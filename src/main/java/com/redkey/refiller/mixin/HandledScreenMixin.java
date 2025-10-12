package sh.redkey.refiller.mixin;

import sh.redkey.refiller.client.gui.QuickStackButton;
import sh.redkey.refiller.client.gui.SortButton;
import sh.redkey.refiller.config.RefillerConfig;
import sh.redkey.refiller.config.SortMode;
import sh.redkey.refiller.network.RefillerPackets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin extends net.minecraft.client.gui.screen.Screen {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;
    @Shadow protected int backgroundHeight;
    
    @Shadow protected abstract Slot getSlotAt(double x, double y);

    @Unique
    private long refiller$lastClickTime = 0;
    @Unique
    private Slot refiller$lastClickedSlot = null;
    @Unique
    private SortButton refiller$sortButton = null;

    protected HandledScreenMixin(net.minecraft.text.Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void refiller$addContainerButtons(CallbackInfo ci) {
        if (!RefillerConfig.get().enabled) return;
        
        HandledScreen<?> self = (HandledScreen<?>) (Object) this;
        
        System.out.println("[Refiller] HandledScreenMixin#init called for: " + self.getClass().getName());
        
        // Only add buttons for GenericContainerScreen and ShulkerBoxScreen
        if (self instanceof GenericContainerScreen || self instanceof ShulkerBoxScreen) {
            System.out.println("[Refiller] Instance check passed! Adding Sort button to container");
            System.out.println("[Refiller] Screen dimensions: x=" + this.x + ", y=" + this.y + ", width=" + this.backgroundWidth + ", height=" + this.backgroundHeight);
            
            // Position small sort button in the title bar area
            // Title bar is typically at y + 6, and we want to fit in the top bar
            int buttonSize = 9; // Small 9x9 button to fit in title bar
            int buttonX = this.x + this.backgroundWidth - buttonSize - 5; // 5px from right edge
            int buttonY = this.y + 5; // 5px from top (in title bar area)
            
            System.out.println("[Refiller] Calculated button position: x=" + buttonX + ", y=" + buttonY + ", size=" + buttonSize);
            
            try {
                // Small sort button for container only
                refiller$sortButton = new SortButton(buttonX, buttonY, true, buttonSize, buttonSize);
                this.addDrawableChild(refiller$sortButton);
                System.out.println("[Refiller] Sort button added successfully: " + refiller$sortButton);
            } catch (Exception e) {
                System.out.println("[Refiller] ERROR adding button: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("[Refiller] Not a container screen (type: " + self.getClass().getSimpleName() + "), skipping");
        }
    }
    
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void refiller$onMouseClicked(net.minecraft.client.gui.Click click, boolean isDoubleClick, CallbackInfoReturnable<Boolean> cir) {
        var cfg = RefillerConfig.get();
        if (!cfg.enabled) return;
        
        HandledScreen<?> self = (HandledScreen<?>) (Object) this;
        
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        
        System.out.println("[Refiller] Screen mouseClicked: button=" + button + " at (" + mouseX + ", " + mouseY + ")");
        
        // Handle right-click on sort buttons to change mode
        if (button == 1) {
            for (var element : self.children()) {
                if (element instanceof SortButton sortBtn && sortBtn.isMouseOver(mouseX, mouseY)) {
                    System.out.println("[Refiller] Right-click detected on SortButton!");
                    
                    SortMode oldMode = cfg.sortMode;
                    cfg.sortMode = cfg.sortMode.next();
                    
                    System.out.println("[Refiller] Sort mode changed: " + oldMode + " -> " + cfg.sortMode);
                    
                    sortBtn.updateTooltip();
                    sh.redkey.refiller.config.ConfigManager.save();
                    
                    // Play sound feedback
                    sortBtn.playDownSound(net.minecraft.client.MinecraftClient.getInstance().getSoundManager());
                    
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        
        // Handle middle-click on sort buttons to sort
        if (button == 2) {
            for (var element : self.children()) {
                if (element instanceof SortButton sortBtn && sortBtn.isMouseOver(mouseX, mouseY)) {
                    System.out.println("[Refiller] Middle-click detected on SortButton, performing sort");
                    sortBtn.playDownSound(net.minecraft.client.MinecraftClient.getInstance().getSoundManager());
                    
                    // Trigger the button's sort action
                    if (sortBtn.isContainerSort()) {
                        RefillerPackets.sendContainerSortRequest();
                    } else {
                        RefillerPackets.sendPlayerSortRequest();
                    }
                    
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        
        if (!cfg.enableDoubleClickSort) return;
        
        // Only handle left-click for double-click detection
        if (button != 0) return;
        
        Slot slot = this.getSlotAt(mouseX, mouseY);
        
        // Check if this is an empty slot
        if (slot == null || !slot.getStack().isEmpty()) {
            refiller$lastClickTime = 0;
            refiller$lastClickedSlot = null;
            return;
        }
        
        long currentTime = System.currentTimeMillis();
        long timeSinceLastClick = currentTime - refiller$lastClickTime;
        
        // Double-click detected (within 500ms)
        if (timeSinceLastClick < 500 && slot == refiller$lastClickedSlot) {
            System.out.println("[Refiller] Double-click detected on empty slot!");
            
            boolean isPlayerSlot = slot.inventory == MinecraftClient.getInstance().player.getInventory();
            
            // Determine which inventory to sort based on sortHighlightedItem config
            if (cfg.sortHighlightedItem) {
                // Sort only the clicked inventory
                if (isPlayerSlot) {
                    RefillerPackets.sendPlayerSortRequest();
                } else {
                    RefillerPackets.sendContainerSortRequest();
                }
            } else {
                // Sort both inventories
                if (isPlayerSlot) {
                    RefillerPackets.sendPlayerSortRequest();
                } else {
                    // Sort container (and potentially player if configured)
                    RefillerPackets.sendContainerSortRequest();
                }
            }
            
            refiller$lastClickTime = 0;
            refiller$lastClickedSlot = null;
            cir.setReturnValue(true);
        } else {
            // First click - record it
            refiller$lastClickTime = currentTime;
            refiller$lastClickedSlot = slot;
        }
    }
    
}

