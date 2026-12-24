package so.alaz.refiller.client.gui;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import so.alaz.refiller.client.ClientActions;
import so.alaz.refiller.metrics.RefillerMetrics;

public final class QuickStackButton extends Button.Plain {
    public QuickStackButton(int x, int y) {
        super(x, y, 16, 16, Component.literal("↓"), button -> ClientActions.quickStack(RefillerMetrics.QuickStackTrigger.BUTTON), DEFAULT_NARRATION);
        setTooltip(Tooltip.create(Component.translatable("refiller.button.quickstack.tooltip")));
    }
}
