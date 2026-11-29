package so.alaz.refiller.config;

import java.util.Locale;

/** Which inventories a sort gesture on a container screen sorts. */
public enum SortScope {
    /** The inventory under the cursor: the player's own or the container's. */
    HOVERED,
    /** The container and the player's main inventory, each sorted on its own. */
    BOTH;

    public String translationKey() {
        return "refiller.sort_scope." + name().toLowerCase(Locale.ROOT);
    }
}
