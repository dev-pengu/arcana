package io.pengudev.arcana.research.arcanum;

import net.minecraft.network.chat.Component;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Text on an arcanum page: either a text component, such as a translated or styled one, or a plain
 * string. Exactly one of the two is set; use the constructors that take one value.
 *
 * <p>
 * In JSON, a plain string is written as a JSON string and a component in the usual text component
 * format, e.g. {@code {"translate": "..."}}.
 *
 * @param component the text as a component, or {@code null} if it is a plain string
 * @param string    the text as a plain string, or {@code null} if it is a component
 */
public record ArcanumText(@Nullable Component component, @Nullable String string) {

    /** Creates text from a component. */
    public ArcanumText(Component component) {
        this(component, null);
    }

    /** Creates text from a plain string. */
    public ArcanumText(@NotNull String string) {
        this(null, string);
    }

    /**
     * Writes the text as JSON: a JSON string for a plain string, or a text component otherwise. Read
     * it back with {@link #deserialize(JsonElement)}.
     */
    public JsonElement serialize() {
        if (this.component != null) {
            return Component.Serializer.toJsonTree(this.component);
        }
        return new JsonPrimitive(this.string);
    }

    /**
     * Reads text written by {@link #serialize()}: a JSON string is kept as a string, anything else is
     * read as a text component.
     *
     * @throws JsonParseException if it isn't a valid component
     */
    public static ArcanumText deserialize(JsonElement json) {
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            return new ArcanumText(json.getAsString());
        }
        Component component = Component.Serializer.fromJson(json);
        if (component == null) {
            throw new JsonParseException("Expected text, got " + json);
        }
        return new ArcanumText(component);
    }

    /** Returns whichever of {@link #component()} and {@link #string()} is set. */
    public Object value() {
        return this.component == null ? this.string : this.component;
    }
}
