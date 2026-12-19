package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.RecipeEntryPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/**
 * A page showing a recipe of any type; the arcanum works out how to draw it from the recipe:
 *
 * <pre>{@code
 * {
 *   "type": "arcana:recipe",
 *   "anchor": "",                          // optional
 *   "title": "Arcane Workbench",           // optional; a string or a text component
 *   "recipe_id": "arcana:arcane_workbench",
 *   "text": "..."                          // optional; a string or a text component
 * }
 * }</pre>
 *
 * The recipe isn't checked when the page loads, because recipes load at the same time.
 */
public record RecipePage(String anchor, @Nullable ArcanumText title, String recipeId, @Nullable ArcanumText text)
        implements RecipeEntryPage {

    public static final ResourceLocation TYPE = Constants.resource("recipe");

    public static RecipePage read(ResourceLocation type, String anchor, JsonObject json) {
        String recipeId = GsonHelper.getAsString(json, "recipe_id");
        if (ResourceLocation.tryParse(recipeId) == null) {
            throw new com.google.gson.JsonParseException("Invalid 'recipe_id': " + recipeId);
        }
        return new RecipePage(anchor,
                json.has("title") ? ArcanumText.deserialize(json.get("title")) : null,
                recipeId,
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
        json.addProperty("recipe_id", recipeId);
        if (text != null) {
            json.add("text", text.serialize());
        }
        return json;
    }
}
