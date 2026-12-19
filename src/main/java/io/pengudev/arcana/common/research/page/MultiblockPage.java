package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.MultiblockEntryPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

/**
 * A page showing how to assemble a multiblock:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:multiblock",
 *   "anchor": "",                          // optional
 *   "title": "Research Table",             // optional, default what it makes; a string or a text component
 *   "multiblock": "arcana:research_table",
 *   "text": "..."                          // optional; a string or a text component
 * }
 * }</pre>
 *
 * The multiblock isn't checked when the page loads, so a page can name another mod's multiblock
 * whether or not it is installed.
 */
public record MultiblockPage(String anchor, @Nullable ArcanumText title, ResourceLocation multiblock,
                             @Nullable ArcanumText text)
        implements MultiblockEntryPage {

    public static final ResourceLocation TYPE = Constants.resource("multiblock");

    public static MultiblockPage read(ResourceLocation type, String anchor, JsonObject json) {
        String multiblock = GsonHelper.getAsString(json, "multiblock");
        ResourceLocation id = ResourceLocation.tryParse(multiblock);
        if (id == null) {
            throw new JsonParseException("Invalid 'multiblock': " + multiblock);
        }
        return new MultiblockPage(anchor,
                json.has("title") ? ArcanumText.deserialize(json.get("title")) : null,
                id,
                json.has("text") ? ArcanumText.deserialize(json.get("text")) : null);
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
        json.addProperty("multiblock", multiblock.toString());
        if (text != null) {
            json.add("text", text.serialize());
        }
        return json;
    }
}
