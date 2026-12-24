package so.alaz.refiller.metrics;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorReporterTest {
    private final List<String> delivered = new ArrayList<>();

    @BeforeEach
    @AfterEach
    void reset() {
        ErrorReporter.resetForTests();
    }

    private static Throwable withFrame(String className) {
        Throwable error = new IllegalStateException("test");
        error.setStackTrace(new StackTraceElement[]{new StackTraceElement(className, "run", "X.java", 1)});
        return error;
    }

    @Test
    void startupReportsAreHeldAndDeliveredWhenASinkAttaches() {
        ErrorReporter.report("config:server:load", new IllegalStateException("a"));
        ErrorReporter.report("config:client:load", new IllegalStateException("b"));

        ErrorReporter.attach((source, error) -> delivered.add(source));

        assertThat(delivered).containsExactly("config:server:load", "config:client:load");
    }

    @Test
    void closingStartupWithoutASinkDropsWhatWasHeld() {
        ErrorReporter.report("config:server:load", new IllegalStateException("a"));

        ErrorReporter.closeStartup();
        ErrorReporter.report("config:client:save", new IllegalStateException("b"));
        ErrorReporter.attach((source, error) -> delivered.add(source));

        assertThat(delivered).isEmpty();
    }

    @Test
    void eachSourceReportsOncePerProcess() {
        ErrorReporter.attach((source, error) -> delivered.add(source));

        ErrorReporter.report("commit:sort:rejected", new IllegalStateException("a"));
        ErrorReporter.report("commit:sort:rejected", new IllegalStateException("b"));
        ErrorReporter.report("commit:sort:stale", new IllegalStateException("c"));

        assertThat(delivered).containsExactly("commit:sort:rejected", "commit:sort:stale");
    }

    @Test
    void reportsAfterDetachAreDropped() {
        ErrorReporter.closeStartup();
        ErrorReporter.attach((source, error) -> delivered.add(source));
        ErrorReporter.detach();

        ErrorReporter.report("operation:sort", new IllegalStateException("a"));

        assertThat(delivered).isEmpty();
    }

    @Test
    void aThrowingSinkDoesNotEscape() {
        ErrorReporter.attach((source, error) -> {
            throw new IllegalStateException("sink failed");
        });

        ErrorReporter.report("operation:quickstack", new IllegalStateException("a"));
    }

    @Test
    void ownFrameCountsAndSharedPrefixDoesNot() {
        assertThat(ErrorReporter.hasOwnFrame(withFrame("so.alaz.refiller.server.SortService"))).isTrue();
        assertThat(ErrorReporter.hasOwnFrame(withFrame("so.alaz.refillerplus.Other"))).isFalse();
        assertThat(ErrorReporter.hasOwnFrame(withFrame("net.minecraft.server.MinecraftServer"))).isFalse();
    }

    @Test
    void ownFrameInACauseCountsAndCyclesTerminate() {
        Throwable outer = withFrame("net.minecraft.server.MinecraftServer");
        Throwable inner = withFrame("net.minecraft.world.Container");
        outer.initCause(inner);
        assertThat(ErrorReporter.hasOwnFrame(outer)).isFalse();

        Throwable own = withFrame("so.alaz.refiller.core.PlanCommitter");
        Throwable wrapper = withFrame("net.minecraft.server.MinecraftServer");
        wrapper.initCause(own);
        assertThat(ErrorReporter.hasOwnFrame(wrapper)).isTrue();

        Throwable a = withFrame("x.A");
        Throwable b = withFrame("x.B");
        a.initCause(b);
        b.initCause(a);
        assertThat(ErrorReporter.hasOwnFrame(a)).isFalse();
    }
}
