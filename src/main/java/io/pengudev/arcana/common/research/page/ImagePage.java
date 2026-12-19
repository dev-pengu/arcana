package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.ImageEntryPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

/**
 * A page showing a picture:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:image",
 *   "anchor": "",                                         // optional
 *   "title": "The Primal Aspects",                        // optional; a string or a text component
 *   "image": "arcana:textures/research/elements_diagram.png",
 *   "u": 0, "v": 0,                                       // optional; the picture's top left, default 0
 *   "width": 104, "height": 140,                          // the picture's size
 *   "texture_width": 256, "texture_height": 256,          // optional; default the picture's size
 *   "scale": 0.75,                                        // optional; default 1, its own size
 *   "text": "..."                                         // optional; a string or a text component
 * }
 * }</pre>
 *
 * Without {@code texture_width} and {@code texture_height} the picture is the whole texture. A
 * picture that, scaled, is bigger than a page's writing area, 105 by 145, is refused: scale a big
 * one down to fit, leaving room for its title.
 */
public record ImagePage(String anchor, @Nullable ArcanumText title, ResourceLocation image, int u, int v, int width,
                        int height, int textureWidth, int textureHeight, float scale, @Nullable ArcanumText text)
        implements ImageEntryPage {

    public static final ResourceLocation TYPE = Constants.resource("image");

    public ImagePage {
        if (scale <= 0) {
            throw new JsonParseException("An image page's scale must be above 0, not " + scale);
        }
        int drawnWidth = Math.round(width * scale);
        int drawnHeight = Math.round(height * scale);
        if (width <= 0 || height <= 0 || drawnWidth > PageLayout.PAGE_WIDTH || drawnHeight > PageLayout.PAGE_HEIGHT) {
            throw new JsonParseException("An image page's picture, as drawn, must be from 1x1 to %sx%s, not %sx%s"
                    .formatted(PageLayout.PAGE_WIDTH, PageLayout.PAGE_HEIGHT, drawnWidth, drawnHeight));
        }
        if (u < 0 || v < 0 || u + width > textureWidth || v + height > textureHeight) {
            throw new JsonParseException("An image page's picture at %s,%s, %sx%s, isn't inside its %sx%s texture"
                    .formatted(u, v, width, height, textureWidth, textureHeight));
        }
    }

    public static ImagePage read(ResourceLocation type, String anchor, JsonObject json) {
        String image = GsonHelper.getAsString(json, "image");
        ResourceLocation texture = ResourceLocation.tryParse(image);
        if (texture == null) {
            throw new JsonParseException("Invalid 'image': " + image);
        }
        int width = GsonHelper.getAsInt(json, "width");
        int height = GsonHelper.getAsInt(json, "height");
        return new ImagePage(anchor,
                json.has("title") ? ArcanumText.deserialize(json.get("title")) : null,
                texture,
                GsonHelper.getAsInt(json, "u", 0),
                GsonHelper.getAsInt(json, "v", 0),
                width,
                height,
                GsonHelper.getAsInt(json, "texture_width", width),
                GsonHelper.getAsInt(json, "texture_height", height),
                GsonHelper.getAsFloat(json, "scale", 1),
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
        json.addProperty("image", image.toString());
        if (u != 0) {
            json.addProperty("u", u);
        }
        if (v != 0) {
            json.addProperty("v", v);
        }
        json.addProperty("width", width);
        json.addProperty("height", height);
        if (textureWidth != width) {
            json.addProperty("texture_width", textureWidth);
        }
        if (textureHeight != height) {
            json.addProperty("texture_height", textureHeight);
        }
        if (scale != 1) {
            json.addProperty("scale", scale);
        }
        if (text != null) {
            json.add("text", text.serialize());
        }
        return json;
    }
}
