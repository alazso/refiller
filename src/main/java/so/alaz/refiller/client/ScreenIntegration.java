package so.alaz.refiller.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.Slot;
import com.mojang.blaze3d.platform.InputConstants;
import so.alaz.refiller.client.gui.QuickStackButton;
import so.alaz.refiller.client.gui.SortButton;
import so.alaz.refiller.config.ClientConfig;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.config.SortScope;
import so.alaz.refiller.metrics.RefillerMetrics;
import so.alaz.refiller.mixin.client.AbstractContainerScreenAccessor;
import so.alaz.refiller.network.SortTarget;

import java.util.List;

/**
 * Buttons and sort gestures for the player inventory, chest and shulker box screens. Other screens,
 * including the creative inventory and modded subclasses, are left alone. A gesture is taken only
 * on an empty, active slot while the cursor holds nothing; every other click goes to the game.
 */
public final class ScreenIntegration {
    private static final long DOUBLE_CLICK_MILLIS = 500;

    private static Slot lastClickedSlot;
    private static long lastClickTime;

    private ScreenIntegration() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!isSupported(screen)) {
                return;
            }
            AbstractContainerScreen<?> containerScreen = (AbstractContainerScreen<?>) screen;
            lastClickedSlot = null;
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> allowClick(containerScreen, event));
            ClientConfig cfg = ClientConfigManager.get();
            if (!cfg.enabled || !cfg.showButtons) {
                return;
            }
            List<AbstractWidget> widgets = Screens.getWidgets(screen);
            if (screen instanceof InventoryScreen) {
                QuickStackButton quickStack = new QuickStackButton(0, 0);
                SortButton sort = new SortButton(0, 0, 16, SortTarget.PLAYER);
                widgets.add(quickStack);
                widgets.add(sort);
                beforeEachFrame(screen, () -> {
                    AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
                    int x = a.refiller$getLeftPos() + a.refiller$getImageWidth() - 38;
                    int y = a.refiller$getTopPos() + 5;
                    quickStack.setX(x);
                    quickStack.setY(y);
                    sort.setX(x + 18);
                    sort.setY(y);
                    updateAvailability(quickStack, sort);
                });
            } else {
                SortButton sort = new SortButton(0, 0, 9, SortTarget.CONTAINER);
                widgets.add(sort);
                beforeEachFrame(screen, () -> {
                    AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
                    sort.setX(a.refiller$getLeftPos() + a.refiller$getImageWidth() - 14);
                    sort.setY(a.refiller$getTopPos() + 5);
                    updateAvailability(sort);
                });
            }
        });
    }

    private static void beforeEachFrame(Screen screen, Runnable action) {
        //? if >=26.4 {
        /*ScreenEvents.beforeExtract(screen).register((s, graphics) -> action.run());
        *///?} else {
        ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> action.run());
        //?}
    }

    private static Slot slotAt(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        //? if >=26.4 {
        /*var widget = ((AbstractContainerScreenAccessor) screen).refiller$getHoveredSlotWidget();
        return widget == null ? null : widget.slot();
        *///?} else {
        return ((AbstractContainerScreenAccessor) screen).refiller$getSlotAt(mouseX, mouseY);
        //?}
    }

    private static boolean isVisible(AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }

    private static boolean isSupported(Screen screen) {
        return screen instanceof InventoryScreen
            || screen.getClass() == ContainerScreen.class
            || screen.getClass() == ShulkerBoxScreen.class;
    }

    private static void updateAvailability(AbstractWidget... widgets) {
        boolean supported = ClientState.serverSupported();
        for (AbstractWidget widget : widgets) {
            if (widget.active != supported) {
                widget.active = supported;
                if (!supported) {
                    widget.setTooltip(Tooltip.create(Component.translatable("refiller.message.server_missing")));
                } else if (widget instanceof SortButton sort) {
                    sort.refresh();
                } else {
                    widget.setTooltip(Tooltip.create(Component.translatable("refiller.button.quickstack.tooltip")));
                }
            }
        }
    }

    private static boolean allowClick(AbstractContainerScreen<?> screen, MouseButtonEvent event) {
        ClientConfig cfg = ClientConfigManager.get();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.enabled || mc.player == null) {
            return true;
        }
        int button = event.button();
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof SortButton sort && isVisible(sort) && sort.isMouseOver(event.x(), event.y())) {
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    cfg.sortMode = cfg.sortMode.next();
                    RefillerMetrics.sortModeSwitched();
                    ClientConfigManager.save();
                    refreshSortButtons(screen);
                    sort.playDownSound(mc.getSoundManager());
                    return false;
                }
                if (button == InputConstants.MOUSE_BUTTON_MIDDLE && sort.active) {
                    sort.playDownSound(mc.getSoundManager());
                    sort.trigger();
                    return false;
                }
                return true;
            }
        }
        if (!screen.getMenu().getCarried().isEmpty()) {
            lastClickedSlot = null;
            return true;
        }
        Slot slot = slotAt(screen, event.x(), event.y());
        if (slot == null || slot.hasItem() || !slot.isActive()) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                lastClickedSlot = null;
            }
            return true;
        }
        SortTarget target = targetFor(screen, slot, cfg);
        if (target == null) {
            return true;
        }
        if (button == InputConstants.MOUSE_BUTTON_MIDDLE && cfg.enableMiddleClickSort) {
            ClientActions.sort(target, RefillerMetrics.SortTrigger.SLOT_MIDDLE_CLICK);
            return false;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT && cfg.enableDoubleClickSort) {
            long now = Util.getMillis();
            if (slot == lastClickedSlot && now - lastClickTime <= DOUBLE_CLICK_MILLIS) {
                lastClickedSlot = null;
                ClientActions.sort(target, RefillerMetrics.SortTrigger.SLOT_DOUBLE_CLICK);
                return false;
            }
            lastClickedSlot = slot;
            lastClickTime = now;
        }
        return true;
    }

    private static SortTarget targetFor(AbstractContainerScreen<?> screen, Slot slot, ClientConfig cfg) {
        boolean playerSlot = slot.container == Minecraft.getInstance().player.getInventory();
        if (screen instanceof InventoryScreen) {
            return playerSlot ? SortTarget.PLAYER : null;
        }
        if (cfg.sortScope == SortScope.BOTH) {
            return SortTarget.BOTH;
        }
        return playerSlot ? SortTarget.PLAYER : SortTarget.CONTAINER;
    }

    private static void refreshSortButtons(Screen screen) {
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof SortButton sort) {
                sort.refresh();
            }
        }
    }
}
