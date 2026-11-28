package io.github.bpickering2108.remindme.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OnceReporterTest {

    @Test
    void warnsOncePerCause() {
        List<String> warnings = new ArrayList<>();
        OnceReporter reporter = new OnceReporter(new Reporter() {
            @Override
            public void info(String message) {
            }

            @Override
            public void warn(String message, Throwable error) {
                warnings.add(message);
            }
        });

        assertTrue(reporter.warnOnce("disk", "first", null));
        assertFalse(reporter.warnOnce("disk", "second", null));
        assertTrue(reporter.warnOnce("other", "third", null));

        assertEquals(List.of("first", "third"), warnings);
    }

    @Test
    void nullSinkIsSafe() {
        new OnceReporter(null).warnOnce("x", "y", new RuntimeException());
    }
}
