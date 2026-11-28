package io.github.bpickering2108.remindme.core.storage;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import io.github.bpickering2108.remindme.core.model.Condition;
import java.io.IOException;

/**
 * Reads and writes {@link Condition} as a JSON object with a {@code type} field, for example
 * {@code {"type": "inventory", "item": "minecraft:diamond", "minCount": 3}}.
 *
 * <p>A condition that cannot be read (unknown type, wrong field types) becomes
 * {@link Condition.Unknown} with its original JSON, so one bad entry never loses the file.
 */
final class ConditionAdapter extends TypeAdapter<Condition> {

    static final String INVENTORY = "inventory";
    static final String DIMENSION = "dimension";
    static final String BIOME = "biome";
    static final String XP_LEVEL = "xpLevel";
    static final String PROXIMITY = "proximity";
    static final String ON_LOGIN = "onLogin";

    private static final TypeAdapter<JsonElement> ELEMENTS = new Gson().getAdapter(JsonElement.class);

    @Override
    public void write(JsonWriter out, Condition condition) throws IOException {
        if (condition == null) {
            out.nullValue();
            return;
        }
        ELEMENTS.write(out, encode(condition));
    }

    @Override
    public Condition read(JsonReader in) throws IOException {
        JsonElement element = JsonParser.parseReader(in);
        if (element.isJsonNull()) {
            return null;
        }
        return decode(element);
    }

    static JsonElement encode(Condition condition) {
        JsonObject json = new JsonObject();
        switch (condition) {
            case Condition.Inventory c -> {
                json.addProperty("type", INVENTORY);
                json.addProperty("item", c.item());
                json.addProperty("minCount", c.minCount());
            }
            case Condition.Dimension c -> {
                json.addProperty("type", DIMENSION);
                json.addProperty("dimension", c.dimension());
            }
            case Condition.Biome c -> {
                json.addProperty("type", BIOME);
                json.addProperty("biome", c.biome());
            }
            case Condition.XpLevel c -> {
                json.addProperty("type", XP_LEVEL);
                json.addProperty("level", c.level());
            }
            case Condition.Proximity c -> {
                json.addProperty("type", PROXIMITY);
                json.addProperty("dimension", c.dimension());
                json.addProperty("x", c.x());
                json.addProperty("y", c.y());
                json.addProperty("z", c.z());
                json.addProperty("radius", c.radius());
            }
            case Condition.OnLogin c -> json.addProperty("type", ON_LOGIN);
            case Condition.Unknown c -> {
                return unknownToJson(c);
            }
        }
        return json;
    }

    static Condition decode(JsonElement element) {
        String type = "";
        try {
            JsonObject json = element.getAsJsonObject();
            type = json.has("type") ? json.get("type").getAsString() : "";
            return switch (type) {
                case INVENTORY -> new Condition.Inventory(string(json, "item"), integer(json, "minCount"));
                case DIMENSION -> new Condition.Dimension(string(json, "dimension"));
                case BIOME -> new Condition.Biome(string(json, "biome"));
                case XP_LEVEL -> new Condition.XpLevel(integer(json, "level"));
                case PROXIMITY -> new Condition.Proximity(string(json, "dimension"),
                        integer(json, "x"), integer(json, "y"), integer(json, "z"), integer(json, "radius"));
                case ON_LOGIN -> new Condition.OnLogin();
                default -> new Condition.Unknown(type, element.toString());
            };
        } catch (RuntimeException e) {
            // Wrong shape or field types: keep the original so it is written back unchanged.
            return new Condition.Unknown(type, element.toString());
        }
    }

    private static JsonElement unknownToJson(Condition.Unknown unknown) {
        try {
            return JsonParser.parseString(unknown.rawJson());
        } catch (RuntimeException e) {
            JsonObject json = new JsonObject();
            json.addProperty("type", unknown.type() == null ? "" : unknown.type());
            return json;
        }
    }

    private static String string(JsonObject json, String field) {
        JsonElement value = json.get(field);
        return (value == null || value.isJsonNull()) ? "" : value.getAsString();
    }

    private static int integer(JsonObject json, String field) {
        JsonElement value = json.get(field);
        return (value == null || value.isJsonNull()) ? 0 : value.getAsInt();
    }
}
