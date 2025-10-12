package sh.redkey.refiller.config;

public enum SortMode {
    NAME("Name", "Sorts items alphabetically by name"),
    CATEGORY("Category", "Groups similar items together");

    private final String displayName;
    private final String description;

    SortMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public SortMode next() {
        SortMode[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public SortMode previous() {
        SortMode[] values = values();
        return values[(this.ordinal() - 1 + values.length) % values.length];
    }
}

