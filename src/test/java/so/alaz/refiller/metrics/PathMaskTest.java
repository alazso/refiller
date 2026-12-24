package so.alaz.refiller.metrics;

import com.google.gson.JsonArray;
import dev.faststats.ErrorTracker;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class PathMaskTest {

    private static String reportedMessage(Throwable error) throws ReflectiveOperationException {
        ErrorTracker tracker = ErrorTracker.contextUnaware();
        RefillerFastStats.maskLocalPaths(tracker);
        tracker.trackError(error);
        Method fullData = tracker.getClass().getMethod("getFullData");
        fullData.setAccessible(true);
        JsonArray reports = (JsonArray) fullData.invoke(tracker);
        return reports.get(0).getAsJsonObject().get("message").getAsString();
    }

    @Test
    void theGameDirectoryIsReplaced() throws ReflectiveOperationException {
        Path file = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize().resolve("config").resolve("refiller.json");

        String message = reportedMessage(new IOException(file.toString()));

        assertThat(message).doesNotContain(FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize().toString())
            .startsWith("<game dir>");
    }

    @Test
    void theHomeDirectoryIsReplacedEvenWithASpaceInTheProfileName() throws ReflectiveOperationException {
        Path home = Path.of(System.getProperty("user.home")).toAbsolutePath().normalize();
        Path file = home.resolve("Some Folder").resolve("refiller.json");

        String message = reportedMessage(new IOException(file + " -> " + file));

        assertThat(message).doesNotContain(home.toString()).contains("<home>");
    }
}
