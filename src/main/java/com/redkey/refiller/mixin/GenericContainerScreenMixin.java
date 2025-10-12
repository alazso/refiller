package com.redkey.refiller.mixin;

import com.redkey.refiller.client.gui.QuickStackButton;
import com.redkey.refiller.client.gui.SortButton;
import com.redkey.refiller.config.RefillerConfig;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GenericContainerScreen.class)
public abstract class GenericContainerScreenMixin extends HandledScreen<GenericContainerScreenHandler> {
    public GenericContainerScreenMixin(GenericContainerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"), remap = false)
    private void refiller$addButtons(CallbackInfo ci) {
        if (!RefillerConfig.get().enabled) return;
        System.out.println("[Refiller] Adding QuickStack and Sort buttons to container screen");
        
        // Position buttons side by side in top-right corner
        int baseX = this.x + this.backgroundWidth - 38; // Leave room for both buttons
        int baseY = this.y + 5;
        
        // QuickStack button (left)
        int qsButtonX = baseX;
        int qsButtonY = baseY;
        System.out.println("[Refiller] QuickStack button position: x=" + qsButtonX + ", y=" + qsButtonY);
        this.addDrawableChild(new QuickStackButton(qsButtonX, qsButtonY));
        
        // Sort button (right, for container only)
        int sortButtonX = baseX + 18; // 16px button + 2px spacing
        int sortButtonY = baseY;
        System.out.println("[Refiller] Sort button position: x=" + sortButtonX + ", y=" + sortButtonY);
        this.addDrawableChild(new SortButton(sortButtonX, sortButtonY, true)); // true = container sort
    }
}

