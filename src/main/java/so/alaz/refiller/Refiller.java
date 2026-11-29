package so.alaz.refiller;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Refiller {
    public static final String MOD_ID = "refiller";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private Refiller() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
