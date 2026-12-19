package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.EntityEntryPage;

import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.jetbrains.annotations.Nullable;

/**
 * A page showing an entity, turning slowly:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:entity",
 *   "anchor": "",                           // optional
 *   "title": "Blaze",                       // optional, default the entity's name; a string or a text component
 *   "entity": "minecraft:blaze",
 *   "nbt": "{VillagerData:{profession:\"minecraft:librarian\"}}", // optional SNBT
 *   "scale": 1.0,                           // optional; 1 fits the entity to its box
 *   "height": 80,                           // optional; the box's height in pixels
 *   "rotate": true,                         // optional; false to stand facing the reader
 *   "text": "..."                           // optional; a string or a text component
 * }
 * }</pre>
 *
 * The entity type isn't checked when the page loads, so a page can show another mod's entity
 * whether or not it is installed.
 */
public record EntityPage(String anchor, @Nullable ArcanumText title, ResourceLocation entity, String nbt, float scale,
                         int height, boolean rotate, @Nullable ArcanumText text)
        implements EntityEntryPage {

    public static final ResourceLocation TYPE = Constants.resource("entity");
    public static final int DEFAULT_HEIGHT = 80;

    public EntityPage {
        if (scale <= 0) {
            throw new JsonParseException("An entity page's scale must be above 0, not " + scale);
        }
        if (height <= 0 || height > PageLayout.PAGE_HEIGHT) {
            throw new JsonParseException("An entity page's height must be from 1 to %s, not %s"
                    .formatted(PageLayout.PAGE_HEIGHT, height));
        }
        if (!nbt.isEmpty()) {
            try {
                TagParser.parseTag(nbt);
            } catch (CommandSyntaxException e) {
                throw new JsonParseException("Invalid 'nbt' on an entity page: " + e.getMessage());
            }
        }
    }

    public static EntityPage read(ResourceLocation type, String anchor, JsonObject json) {
        String entity = GsonHelper.getAsString(json, "entity");
        ResourceLocation id = ResourceLocation.tryParse(entity);
        if (id == null) {
            throw new JsonParseException("Invalid 'entity': " + entity);
        }
        return new EntityPage(anchor,
                json.has("title") ? ArcanumText.deserialize(json.get("title")) : null,
                id,
                GsonHelper.getAsString(json, "nbt", ""),
                GsonHelper.getAsFloat(json, "scale", 1),
                GsonHelper.getAsInt(json, "height", DEFAULT_HEIGHT),
                GsonHelper.getAsBoolean(json, "rotate", true),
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
        json.addProperty("entity", entity.toString());
        if (!nbt.isEmpty()) {
            json.addProperty("nbt", nbt);
        }
        if (scale != 1) {
            json.addProperty("scale", scale);
        }
        if (height != DEFAULT_HEIGHT) {
            json.addProperty("height", height);
        }
        if (!rotate) {
            json.addProperty("rotate", false);
        }
        if (text != null) {
            json.add("text", text.serialize());
        }
        return json;
    }
}
