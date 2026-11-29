package so.alaz.refiller.network;

import java.util.Locale;

public enum ResultStatus {
    SUCCESS,
    NOTHING_TO_DO,
    DISABLED,
    DENIED,
    RATE_LIMITED,
    STALE,
    UNSUPPORTED,
    MALFORMED,
    FAILED;

    public String translationKey() {
        return "refiller.result." + name().toLowerCase(Locale.ROOT);
    }

    public static ResultStatus byId(int id) {
        ResultStatus[] values = values();
        return id >= 0 && id < values.length ? values[id] : null;
    }
}
