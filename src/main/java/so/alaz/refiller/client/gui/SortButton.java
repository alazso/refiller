package so.alaz.refiller.client.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import so.alaz.refiller.client.ClientActions;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.config.SortMode;
import so.alaz.refiller.metrics.RefillerMetrics;
import so.alaz.refiller.network.SortTarget;

/** Sorts on left or middle click; right click cycles the sort mode. */
public final class SortButton extends Button.Plain {
    private final SortTarget target;

    public SortButton(int x, int y, int size, SortTarget target) {
        super(x, y, size, size, Component.empty(), button -> ClientActions.sort(target, RefillerMetrics.SortTrigger.BUTTON), DEFAULT_NARRATION);
        this.target = target;
        refresh();
    }

    public SortTarget target() {
        return target;
    }

    public void trigger() {
        ClientActions.sort(target, RefillerMetrics.SortTrigger.BUTTON_MIDDLE_CLICK);
    }

    public void refresh() {
        SortMode mode = ClientConfigManager.get().sortMode;
        Component modeName = Component.translatable(mode.translationKey());
        setMessage(Component.literal("⇅").append(Component.translatable(mode.translationKey() + ".short")));
        setTooltip(Tooltip.create(Component.empty()
            .append(Component.translatable("refiller.button.sort.mode", modeName.copy().withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GRAY))
            .append("\n")
            .append(Component.translatable(mode.translationKey() + ".description").withStyle(ChatFormatting.DARK_GRAY))
            .append("\n\n")
            .append(Component.translatable("refiller.button.sort.help").withStyle(ChatFormatting.GRAY))));
    }
}
