package so.alaz.refiller.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** JSON reading with per-field validation, and atomic writes. */
public final class ConfigIO {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern METRICS_ON = Pattern.compile("\"metrics\"\\s*:\\s*true");

    private ConfigIO() {
    }

    /** Thrown when a file exists but does not hold a JSON object. */
    public static final class MalformedConfigException extends Exception {
        public MalformedConfigException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static JsonObject read(Path file) throws IOException, MalformedConfigException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        try {
            JsonElement element = JsonParser.parseString(text);
            if (!element.isJsonObject()) {
                throw new MalformedConfigException(file.getFileName() + " does not contain a JSON object", null);
            }
            return element.getAsJsonObject();
        } catch (RuntimeException e) {
            throw new MalformedConfigException(file.getFileName() + " is not valid JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Whether the raw text of a file that could not be parsed still says {@code "metrics": true}. An
     * unreadable file counts as metrics off, so a broken file never turns metrics back on.
     */
    public static boolean declaresMetricsOn(Path file) {
        try {
            return METRICS_ON.matcher(Files.readString(file, StandardCharsets.UTF_8)).find();
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Writes through a temporary file in the same directory, then moves it over the target. */
    public static void writeAtomic(Path file, JsonElement json) throws IOException {
        Path dir = file.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path tmp = Files.createTempFile(dir, file.getFileName().toString(), ".tmp");
        try {
            Files.writeString(tmp, GSON.toJson(json) + System.lineSeparator(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /** Copies {@code file} next to itself with {@code suffix} appended, replacing an older copy. */
    public static Path backup(Path file, String suffix) throws IOException {
        Path target = file.resolveSibling(file.getFileName() + suffix);
        Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    public static boolean getBool(JsonObject obj, String key, boolean fallback, List<String> warnings) {
        JsonElement e = obj.get(key);
        if (e == null || e.isJsonNull()) {
            return fallback;
        }
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
            return e.getAsBoolean();
        }
        warnings.add(key + " is not true or false; using " + fallback);
        return fallback;
    }

    /**
     * The {@code metrics} switch: on when the key is missing, and off when it is present but is not
     * {@code true} or {@code false}, so a value meant as off never turns metrics on.
     */
    public static boolean getMetrics(JsonObject obj, List<String> warnings) {
        if (!obj.has("metrics")) {
            return true;
        }
        JsonElement e = obj.get("metrics");
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
            return e.getAsBoolean();
        }
        warnings.add("metrics is not true or false; turning metrics off");
        return false;
    }

    public static int getInt(JsonObject obj, String key, int fallback, int min, int max, List<String> warnings) {
        JsonElement e = obj.get(key);
        if (e == null || e.isJsonNull()) {
            return fallback;
        }
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
            warnings.add(key + " is not a number; using " + fallback);
            return fallback;
        }
        double raw = e.getAsDouble();
        if (!Double.isFinite(raw) || raw != Math.rint(raw)) {
            warnings.add(key + " is not a whole number; using " + fallback);
            return fallback;
        }
        if (raw < min || raw > max) {
            int clamped = (int) Math.max(min, Math.min(max, raw));
            warnings.add(key + " must be between " + min + " and " + max + "; using " + clamped);
            return clamped;
        }
        return (int) raw;
    }

    public static <E extends Enum<E>> E getEnum(JsonObject obj, String key, Class<E> type, E fallback, List<String> warnings) {
        JsonElement e = obj.get(key);
        if (e == null || e.isJsonNull()) {
            return fallback;
        }
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            String name = e.getAsString().trim().toUpperCase(Locale.ROOT);
            for (E value : type.getEnumConstants()) {
                if (value.name().equals(name)) {
                    return value;
                }
            }
        }
        warnings.add(key + " is not one of " + List.of(type.getEnumConstants()) + "; using " + fallback);
        return fallback;
    }

    public static JsonPrimitive enumValue(Enum<?> value) {
        return new JsonPrimitive(value.name());
    }
}
