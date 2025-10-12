package com.redkey.refiller.client.gui;

import com.redkey.refiller.network.RefillerPackets;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class SortButton extends ButtonWidget {
    public SortButton(int x, int y, boolean isContainerSort) {
        super(x, y, 16, 16, Text.literal("S"), 
              btn -> {
                  if (isContainerSort) {
                      RefillerPackets.sendContainerSortRequest();
                  } else {
                      RefillerPackets.sendPlayerSortRequest();
                  }
              }, 
              DEFAULT_NARRATION_SUPPLIER);
    }
}

