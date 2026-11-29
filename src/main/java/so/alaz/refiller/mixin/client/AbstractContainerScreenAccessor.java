package so.alaz.refiller.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int refiller$getLeftPos();

    @Accessor("topPos")
    int refiller$getTopPos();

    @Accessor("imageWidth")
    int refiller$getImageWidth();

    @Invoker("getHoveredSlot")
    Slot refiller$getSlotAt(double mouseX, double mouseY);
}
