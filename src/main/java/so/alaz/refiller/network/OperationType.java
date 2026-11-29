package so.alaz.refiller.network;

public enum OperationType {
    QUICKSTACK,
    SORT;

    public static OperationType byId(int id) {
        OperationType[] values = values();
        return id >= 0 && id < values.length ? values[id] : null;
    }
}
