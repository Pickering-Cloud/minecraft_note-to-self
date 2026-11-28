package io.github.bpickering2108.remindme.core.storage;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import io.github.bpickering2108.remindme.core.model.FiringPolicy;
import java.io.IOException;

/** Writes firing modes as {@code "oneShot"} or {@code "repeating"}. Unknown values read as null (one-shot). */
final class FiringModeAdapter extends TypeAdapter<FiringPolicy.Mode> {

    static final String ONE_SHOT = "oneShot";
    static final String REPEATING = "repeating";

    @Override
    public void write(JsonWriter out, FiringPolicy.Mode mode) throws IOException {
        if (mode == null) {
            out.nullValue();
        } else {
            out.value(mode == FiringPolicy.Mode.REPEATING ? REPEATING : ONE_SHOT);
        }
    }

    @Override
    public FiringPolicy.Mode read(JsonReader in) throws IOException {
        if (in.peek() != JsonToken.STRING) {
            in.skipValue();
            return null;
        }
        String value = in.nextString();
        if (REPEATING.equalsIgnoreCase(value)) {
            return FiringPolicy.Mode.REPEATING;
        }
        if (ONE_SHOT.equalsIgnoreCase(value)) {
            return FiringPolicy.Mode.ONE_SHOT;
        }
        return null;
    }
}
