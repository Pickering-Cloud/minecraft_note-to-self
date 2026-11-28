package io.github.bpickering2108.remindme.core.storage;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * Writes timestamps as readable ISO-8601 strings such as {@code 2026-11-28T14:05:00Z}.
 * Reads those, or epoch milliseconds. An unreadable value becomes null rather than failing the
 * whole file; the model then substitutes a default.
 */
final class InstantAdapter extends TypeAdapter<Instant> {

    @Override
    public void write(JsonWriter out, Instant value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value.toString());
        }
    }

    @Override
    public Instant read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        if (token == JsonToken.NUMBER) {
            return Instant.ofEpochMilli(in.nextLong());
        }
        if (token == JsonToken.STRING) {
            try {
                return Instant.parse(in.nextString());
            } catch (DateTimeParseException e) {
                return null;
            }
        }
        in.skipValue();
        return null;
    }
}
