package so.alaz.refiller.network;

public enum SortTarget {
    PLAYER,
    CONTAINER,
    BOTH;

    public boolean includesPlayer() {
        return this != CONTAINER;
    }

    public boolean includesContainer() {
        return this != PLAYER;
    }

    public static SortTarget byId(int id) {
        SortTarget[] values = values();
        return id >= 0 && id < values.length ? values[id] : null;
    }
}
