package so.alaz.refiller;

import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.BeforeAll;

/**
 * Bootstraps the registries once and binds the default item components, so tests can build real
 * item stacks. Item tags are not bound, so tag checks are false here.
 */
public abstract class MinecraftTest {
    private static boolean ready;

    @BeforeAll
    static synchronized void bootstrap() {
        if (ready) {
            return;
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
            .forEach(DataComponentInitializers.PendingComponents::apply);
        MappedRegistry<Item> items = (MappedRegistry<Item>) BuiltInRegistries.ITEM;
        items.bindAllTagsToEmpty();
        items.freeze();
        ready = true;
    }
}
