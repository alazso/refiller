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
public abstract class HandledScreenMixin {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;
    
    @Shadow
    protected abstract <T extends net.minecraft.client.gui.Element & net.minecraft.client.gui.Drawable & net.minecraft.client.gui.Selectable> T addDrawableChild(T drawableElement);

    @Inject(method = "init", at = @At("TAIL"))
    private void refiller$addContainerButtons(CallbackInfo ci) {
        if (!RefillerConfig.get().enabled) return;
        
        HandledScreen<?> self = (HandledScreen<?>) (Object) this;
        
        System.out.println("[Refiller] HandledScreenMixin#init called for: " + self.getClass().getName());
        
        // Only add buttons for GenericContainerScreen and ShulkerBoxScreen
        if (self instanceof GenericContainerScreen || self instanceof ShulkerBoxScreen) {
            System.out.println("[Refiller] Instance check passed! Adding Sort button to container");
            
            // Position sort button in top-right corner
            int buttonX = this.x + this.backgroundWidth - 20;
            int buttonY = this.y + 5;
            
            System.out.println("[Refiller] Button position: x=" + buttonX + ", y=" + buttonY);
            
            // Sort button for container only
            this.addDrawableChild(new SortButton(buttonX, buttonY, true)); // true = container sort
            System.out.println("[Refiller] Sort button added successfully");
        } else {
            System.out.println("[Refiller] Not a container screen, skipping");
        }
    }
}

