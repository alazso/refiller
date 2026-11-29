package so.alaz.refiller.config;

/** Which nearby containers QuickStack may put an item into. */
public enum DepositPolicy {
    /** Only containers that already hold the same item with the same components. */
    MATCHING_ONLY,
    /**
     * Matching containers first; then each container that was completely empty when the operation
     * started takes the first remaining item kind, and only that kind.
     */
    MATCHING_OR_EMPTY_CONTAINER;

    public String translationKey() {
        return "refiller.deposit_policy." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public static DepositPolicy byId(int id) {
        DepositPolicy[] values = values();
        return id >= 0 && id < values.length ? values[id] : null;
    }
}
