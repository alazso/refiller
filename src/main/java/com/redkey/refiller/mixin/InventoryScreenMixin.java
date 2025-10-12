package com.redkey.refiller.mixin;

import com.redkey.refiller.client.gui.QuickStackButton;
import com.redkey.refiller.client.gui.SortButton;
import com.redkey.refiller.config.RefillerConfig;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> {
    @Unique
    private SortButton refiller$playerSortButton = null;
    
    public InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) { 
        super(handler, inventory, title); 
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void refiller$addButtons(CallbackInfo ci) {
        if (!RefillerConfig.get().enabled) return;
        System.out.println("[Refiller] Adding QuickStack and Sort buttons to inventory screen");
        
        // Position buttons side by side in top-right corner
        int baseX = this.x + this.backgroundWidth - 38; // Leave room for both buttons
        int baseY = this.y + 5;
        
        // QuickStack button (left)
        int qsButtonX = baseX;
        int qsButtonY = baseY;
        System.out.println("[Refiller] QuickStack button position: x=" + qsButtonX + ", y=" + qsButtonY);
        this.addDrawableChild(new QuickStackButton(qsButtonX, qsButtonY));
        
        // Sort button (right, for player inventory) - store reference for event handling
        int sortButtonX = baseX + 18; // 16px button + 2px spacing
        int sortButtonY = baseY;
        System.out.println("[Refiller] Sort button position: x=" + sortButtonX + ", y=" + sortButtonY);
        refiller$playerSortButton = new SortButton(sortButtonX, sortButtonY, false); // false = player sort
        this.addDrawableChild(refiller$playerSortButton);
    }
    
    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void refiller$onMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount, CallbackInfoReturnable<Boolean> cir) {
        var cfg = RefillerConfig.get();
        if (!cfg.enabled || refiller$playerSortButton == null) return;
        
        // Check if mouse is over sort button
        if (refiller$playerSortButton.isMouseOver(mouseX, mouseY)) {
            refiller$playerSortButton.handleScroll(verticalAmount);
            cir.setReturnValue(true);
        }
    }
    
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void refiller$onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        var cfg = RefillerConfig.get();
        if (!cfg.enabled || refiller$playerSortButton == null) return;
        
        // Handle middle-click on sort button
        if (button == 2 && refiller$playerSortButton.isMouseOver(mouseX, mouseY)) {
            refiller$playerSortButton.handleMiddleClick();
            cir.setReturnValue(true);
        }
    }
}
