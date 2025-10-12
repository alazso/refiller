package com.redkey.refiller.client.gui;

import com.redkey.refiller.network.RefillerPackets;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class SortButton extends ButtonWidget {
    public SortButton(int x, int y, boolean isContainerSort, int width, int height) {
        super(x, y, width, height, Text.literal("⇅"), // Up-down arrow for sorting
              btn -> {
                  if (isContainerSort) {
                      RefillerPackets.sendContainerSortRequest();
                  } else {
                      RefillerPackets.sendPlayerSortRequest();
                  }
              }, 
              DEFAULT_NARRATION_SUPPLIER);
    }
    
    // Convenience constructor for default size (player inventory)
    public SortButton(int x, int y, boolean isContainerSort) {
        this(x, y, isContainerSort, 16, 16);
    }
}

