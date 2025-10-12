package com.redkey.refiller.client.gui;

import com.redkey.refiller.network.RefillerPackets;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class QuickStackButton extends ButtonWidget {
    public QuickStackButton(int x, int y) {
        super(x, y, 16, 16, Text.literal("QS"), btn -> RefillerPackets.sendQuickStackRequest(), DEFAULT_NARRATION_SUPPLIER);
    }

    // Don't override render - it's final in this version
}

