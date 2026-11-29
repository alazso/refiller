package so.alaz.refiller.config;

import java.util.Locale;

public enum SortMode {
    NAME,
    CATEGORY;

    public String translationKey() {
        return "refiller.sort_mode." + name().toLowerCase(Locale.ROOT);
    }

    public SortMode next() {
        SortMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static SortMode byId(int id) {
        SortMode[] values = values();
        return id >= 0 && id < values.length ? values[id] : null;
    }
}
