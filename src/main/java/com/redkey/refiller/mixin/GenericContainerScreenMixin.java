package com.redkey.refiller.mixin;

import com.redkey.refiller.client.gui.QuickStackButton;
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

    @Inject(method = "init", at = @At("TAIL"))
    private void refiller$addQuickStackButton(CallbackInfo ci) {
        if (!RefillerConfig.get().enabled) return;
        System.out.println("[Refiller] Adding QuickStack button to container screen");
        // Position the button in the top-right corner of the container screen
        int buttonX = this.x + this.backgroundWidth - 20;
        int buttonY = this.y + 5;
        System.out.println("[Refiller] Button position: x=" + buttonX + ", y=" + buttonY);
        this.addDrawableChild(new QuickStackButton(buttonX, buttonY));
    }
}

