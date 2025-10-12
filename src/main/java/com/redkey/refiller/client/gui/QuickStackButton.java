package com.redkey.refiller.client.gui;

import com.redkey.refiller.network.RefillerPackets;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class QuickStackButton extends ButtonWidget {
    public QuickStackButton(int x, int y, int width, int height) {
        super(x, y, width, height, Text.literal("↓"), btn -> RefillerPackets.sendQuickStackRequest(), DEFAULT_NARRATION_SUPPLIER);
    }
    
    // Convenience constructor for default size
    public QuickStackButton(int x, int y) {
        this(x, y, 16, 16);
    }
}

