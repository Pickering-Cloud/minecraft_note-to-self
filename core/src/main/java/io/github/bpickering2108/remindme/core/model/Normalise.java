package io.github.bpickering2108.remindme.core.model;

import java.time.Instant;
import java.util.UUID;

/** Small helpers that turn missing values from hand-edited or old files into safe defaults. */
final class Normalise {

    private Normalise() {
    }

    static String id(String id) {
        return (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
    }

    static String text(String text) {
        return text == null ? "" : text;
    }

    static Instant time(Instant time) {
        return time == null ? Instant.EPOCH : time;
    }
}
