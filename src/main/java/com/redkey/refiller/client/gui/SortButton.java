package com.redkey.refiller.client.gui;

import com.redkey.refiller.config.RefillerConfig;
import com.redkey.refiller.config.SortMode;
import com.redkey.refiller.network.RefillerPackets;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class SortButton extends ButtonWidget {
    private final boolean isContainerSort;
    
    public SortButton(int x, int y, boolean isContainerSort, int width, int height) {
        super(x, y, width, height, getButtonText(), // Will show mode indicator
              btn -> {
                  if (isContainerSort) {
                      RefillerPackets.sendContainerSortRequest();
                  } else {
                      RefillerPackets.sendPlayerSortRequest();
                  }
              }, 
              DEFAULT_NARRATION_SUPPLIER);
        this.isContainerSort = isContainerSort;
        updateTooltip();
    }
    
    private static Text getButtonText() {
        var cfg = RefillerConfig.get();
        String icon = switch (cfg.sortMode) {
            case NAME -> "⇅N";
            case CATEGORY -> "⇅C";
        };
        return Text.literal(icon);
    }
    
    // Convenience constructor for default size (player inventory)
    public SortButton(int x, int y, boolean isContainerSort) {
        this(x, y, isContainerSort, 16, 16);
    }
    
    public void updateTooltip() {
        var cfg = RefillerConfig.get();
        SortMode mode = cfg.sortMode;
        
        // Update button text to show current mode
        this.setMessage(getButtonText());
        
        Text tooltip = Text.empty()
            .append(Text.literal("Sort: ").formatted(Formatting.GRAY))
            .append(Text.literal(mode.getDisplayName()).formatted(Formatting.YELLOW, Formatting.BOLD))
            .append(Text.literal("\n"))
            .append(Text.literal(mode.getDescription()).formatted(Formatting.DARK_GRAY))
            .append(Text.literal("\n\n"))
            .append(Text.literal("Click").formatted(Formatting.AQUA))
            .append(Text.literal(" to sort").formatted(Formatting.GRAY))
            .append(Text.literal("\n"))
            .append(Text.literal("Scroll").formatted(Formatting.AQUA))
            .append(Text.literal(" to change mode").formatted(Formatting.GRAY));
        
        if (cfg.requireModifierToScroll) {
            tooltip = tooltip.copy()
                .append(Text.literal(" (hold ").formatted(Formatting.DARK_GRAY))
                .append(Text.literal("CTRL").formatted(Formatting.YELLOW))
                .append(Text.literal(")").formatted(Formatting.DARK_GRAY));
        }
        
        this.setTooltip(Tooltip.of(tooltip));
    }
    
    public void handleScroll(double verticalAmount) {
        System.out.println("[Refiller] handleScroll called! verticalAmount=" + verticalAmount);
        var cfg = RefillerConfig.get();
        
        // Check if modifier is required and pressed
        boolean ctrlPressed = GLFW.glfwGetKey(net.minecraft.client.MinecraftClient.getInstance().getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS ||
                              GLFW.glfwGetKey(net.minecraft.client.MinecraftClient.getInstance().getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        
        System.out.println("[Refiller] requireModifierToScroll=" + cfg.requireModifierToScroll + ", ctrlPressed=" + ctrlPressed);
        
        if (cfg.requireModifierToScroll && !ctrlPressed) {
            System.out.println("[Refiller] Modifier required but not pressed, ignoring scroll");
            return;
        }
        
        SortMode oldMode = cfg.sortMode;
        
        // Cycle through sort modes
        if (verticalAmount > 0) {
            cfg.sortMode = cfg.sortMode.next();
        } else if (verticalAmount < 0) {
            cfg.sortMode = cfg.sortMode.previous();
        }
        
        System.out.println("[Refiller] Sort mode changed: " + oldMode + " -> " + cfg.sortMode);
        
        updateTooltip();
        com.redkey.refiller.config.ConfigManager.save();
    }
    
    public void handleMiddleClick() {
        this.playDownSound(net.minecraft.client.MinecraftClient.getInstance().getSoundManager());
        if (isContainerSort) {
            RefillerPackets.sendContainerSortRequest();
        } else {
            RefillerPackets.sendPlayerSortRequest();
        }
    }
    
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        System.out.println("[Refiller] SortButton.mouseScrolled called! amount=" + verticalAmount);
        if (this.isHovered()) {
            System.out.println("[Refiller] Button is hovered, handling scroll");
            handleScroll(verticalAmount);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        System.out.println("[Refiller] SortButton.mouseClicked: button=" + button);
        // Handle middle-click
        if (button == 2 && this.isHovered()) {
            System.out.println("[Refiller] Middle-click detected on SortButton");
            handleMiddleClick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}

