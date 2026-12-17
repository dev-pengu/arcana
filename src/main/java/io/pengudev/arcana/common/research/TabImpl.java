package io.pengudev.arcana.common.research;

import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.Tab;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An arcanum tab loaded from a datapack file:
 *
 * <pre>{@code
 * {
 *   "name": "arcana.arcanum.tab.basics",
 *   "icon": "minecraft:book",                     // or {"id": ..., "Count": ..., "tag": ...}
 *   "sort": 0,                                    // optional, default 0
 *   "background": "arcana:textures/research/basics_bg.png", // optional, default Tab.DEFAULT_BACKGROUND
 *   "unlock_knowledge": "arcana:aspect_theory"    // optional
 * }
 * }</pre>
 *
 * Equal to any other tab with the same id.
 */
public record TabImpl(ResourceLocation id, String name, ItemStack icon, int sort, ResourceLocation background,
                      @Nullable Knowledge unlockKnowledge)
        implements Tab {

    /** A file read but not yet linked: its knowledge is still an id. */
    public record Unlinked(ResourceLocation id, String name, ItemStack icon, int sort, ResourceLocation background,
                           @Nullable ResourceLocation unlockKnowledge) {

        public static Unlinked read(ResourceLocation id, JsonObject json) {
            return new Unlinked(id, GsonHelper.getAsString(json, "name"), ResearchJson.icon(json, "icon"),
                    GsonHelper.getAsInt(json, "sort", 0), background(json),
                    ResearchJson.optionalId(json, "unlock_knowledge"));
        }

        private static ResourceLocation background(JsonObject json) {
            ResourceLocation background = ResearchJson.optionalId(json, "background");
            return background != null ? background : DEFAULT_BACKGROUND;
        }

        public TabImpl link(@Nullable Knowledge knowledge) {
            return new TabImpl(id, name, icon, sort, background, knowledge);
        }
    }

    @Override
    public ItemStack icon() {
        return icon.copy();
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("name", name);
        json.add("icon", ResearchJson.writeIcon(icon));
        json.addProperty("sort", sort);
        json.addProperty("background", background.toString());
        if (unlockKnowledge != null) {
            json.addProperty("unlock_knowledge", unlockKnowledge.id().toString());
        }
        return json;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Tab other && id.equals(other.id());
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public @NotNull String toString() {
        return "Tab[" + id + "]";
    }
}
