package so.alaz.refiller.metrics;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Fabric loads one FastStats copy for every mod that nests one, which may not match the API Refiller
 * was built against, so Refiller must link without any {@code dev.faststats} class.
 */
class FastStatsIsolationTest {
    private static final String PACKAGE = "so.alaz.refiller.";

    /** Redefines Refiller's classes, so the JVM verifies them, and refuses every FastStats class. */
    private static final class HidingLoader extends ClassLoader {
        HidingLoader(ClassLoader parent) {
            super(parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith("dev.faststats.")) {
                throw new ClassNotFoundException(name);
            }
            if (!name.startsWith(PACKAGE)) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded != null) {
                    return loaded;
                }
                try (InputStream in = getParent().getResourceAsStream(resourceOf(name))) {
                    if (in == null) {
                        throw new ClassNotFoundException(name);
                    }
                    byte[] bytes = in.readAllBytes();
                    return defineClass(name, bytes, 0, bytes.length);
                } catch (IOException e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
        }
    }

    private static String resourceOf(String className) {
        return className.replace('.', '/') + ".class";
    }

    private static ClassLoader hidingLoader() {
        return new HidingLoader(FastStatsIsolationTest.class.getClassLoader());
    }

    @Test
    void entrypointsLinkWithoutFastStats() throws ClassNotFoundException {
        ClassLoader loader = hidingLoader();
        for (String name : List.of("RefillerMod", "metrics.MetricsSwitch", "metrics.ErrorReporter",
            "metrics.RefillerMetrics", "server.RefillerServerNetworking")) {
            Class.forName(PACKAGE + name, true, loader);
        }
    }

    @Test
    void startingTheHolderFailsWithALinkageErrorWithoutFastStats() throws ReflectiveOperationException {
        Method start = Class.forName(PACKAGE + "metrics.RefillerFastStats", true, hidingLoader())
            .getMethod("start", boolean.class);

        InvocationTargetException thrown = assertThrows(InvocationTargetException.class, () -> start.invoke(null, false));

        assertThat(thrown.getCause()).isInstanceOf(LinkageError.class);
    }

    @Test
    void onlyTheHolderNamesAFastStatsClass() throws IOException {
        List<String> classes = List.of("RefillerMod", "client.RefillerClient", "client.ClientActions",
            "client.ScreenIntegration", "client.config.ClothConfigScreen", "config.ClientConfigManager",
            "config.ServerPolicyManager", "metrics.MetricsSwitch", "metrics.ErrorReporter", "metrics.RefillerMetrics",
            "metrics.Counter", "metrics.CounterMap", "server.RefillerServerNetworking", "server.QuickStackService",
            "server.SortService", "server.CommitFailures", "server.ProtectionCompat");
        for (String name : classes) {
            try (InputStream in = FastStatsIsolationTest.class.getClassLoader().getResourceAsStream(resourceOf(PACKAGE + name))) {
                assertThat(in).as(name).isNotNull();
                // Class names sit in the constant pool as plain ASCII.
                String constants = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
                assertThat(constants.contains("dev/faststats")).as(name + " names a FastStats class").isFalse();
            }
        }
    }
}
