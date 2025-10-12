package com.redkey.refiller.mixin;

import com.redkey.refiller.client.gui.QuickStackButton;
import com.redkey.refiller.client.gui.SortButton;
import com.redkey.refiller.config.RefillerConfig;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin extends net.minecraft.client.gui.screen.Screen {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;
    @Shadow protected int backgroundHeight;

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
                SortButton sortBtn = new SortButton(buttonX, buttonY, true, buttonSize, buttonSize);
                this.addDrawableChild(sortBtn);
                System.out.println("[Refiller] Sort button added successfully: " + sortBtn);
            } catch (Exception e) {
                System.out.println("[Refiller] ERROR adding button: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("[Refiller] Not a container screen (type: " + self.getClass().getSimpleName() + "), skipping");
        }
    }
}

