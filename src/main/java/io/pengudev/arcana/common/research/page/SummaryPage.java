package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.SummaryEntryPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A bulleted summary of an entry:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:summary",
 *   "anchor": "summary",                       // optional
 *   "title": "In short",                       // optional; a string or a text component
 *   "points": ["Aspects make up everything", {"translate": "..."}]
 * }
 * }</pre>
 */
public record SummaryPage(String anchor, @Nullable ArcanumText title, List<ArcanumText> points)
        implements SummaryEntryPage {

    public static final ResourceLocation TYPE = Constants.resource("summary");

    public SummaryPage {
        points = List.copyOf(points);
    }

    public static SummaryPage read(ResourceLocation type, String anchor, JsonObject json) {
        List<ArcanumText> points = new ArrayList<>();
        JsonArray array = GsonHelper.getAsJsonArray(json, "points");
        if (array.isEmpty()) {
            throw new JsonParseException("'points' can't be empty");
        }
        for (JsonElement point : array) {
            points.add(ArcanumText.deserialize(point));
        }
        return new SummaryPage(anchor, json.has("title") ? ArcanumText.deserialize(json.get("title")) : null,
                points);
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE.toString());
        if (!anchor.isEmpty()) {
            json.addProperty("anchor", anchor);
        }
        if (title != null) {
            json.add("title", title.serialize());
        }
        JsonArray array = new JsonArray();
        points.forEach(point -> array.add(point.serialize()));
        json.add("points", array);
        return json;
    }
}
