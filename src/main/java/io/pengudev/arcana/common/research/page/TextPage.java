package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.TextEntryPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/**
 * A page of text:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:text",
 *   "anchor": "intro",                 // optional
 *   "title": "Aspects",                // optional; a string or a text component
 *   "use_markdown_in_title": false,    // optional
 *   "show_title_separator": true,      // optional
 *   "text": "Everything is made of..." // a string or a text component
 * }
 * }</pre>
 */
public record TextPage(String anchor, @Nullable ArcanumText title, boolean titleIsMarkdown,
                       boolean showTitleSeparator, ArcanumText text)
        implements TextEntryPage {

    public static final ResourceLocation TYPE = Constants.resource("text");

    public static TextPage read(ResourceLocation type, String anchor, JsonObject json) {
        if (!json.has("text")) {
            throw new com.google.gson.JsonParseException("Missing 'text'");
        }
        return new TextPage(anchor,
                json.has("title") ? ArcanumText.deserialize(json.get("title")) : null,
                GsonHelper.getAsBoolean(json, "use_markdown_in_title", false),
                GsonHelper.getAsBoolean(json, "show_title_separator", true),
                ArcanumText.deserialize(json.get("text")));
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
        json.addProperty("use_markdown_in_title", titleIsMarkdown);
        json.addProperty("show_title_separator", showTitleSeparator);
        json.add("text", text.serialize());
        return json;
    }
}
