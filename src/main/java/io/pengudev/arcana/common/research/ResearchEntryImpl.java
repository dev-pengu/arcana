package io.pengudev.arcana.common.research;

import io.pengudev.arcana.common.research.page.EntryPages;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.EntryPage;
import io.pengudev.arcana.research.arcanum.ResearchEntry;
import io.pengudev.arcana.research.arcanum.Tab;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A research entry loaded from a datapack file:
 *
 * <pre>{@code
 * {
 *   "tab": "arcana:basics",
 *   "knowledge": "arcana:arcane_crafting",        // optional; without it the entry is always unlocked
 *   "parents": ["arcana:introduction"],           // optional
 *   "x": 2, "y": 0,
 *   "icon": "minecraft:crafting_table",           // or {"id": ..., "Count": ..., "tag": ...}
 *   "name": {"translate": "..."},                 // a text component
 *   "description": {"translate": "..."},          // a text component
 *   "hidden": false,                              // optional
 *   "show_when_any_parent_unlocked": false,       // optional
 *   "secret": false,                              // optional
 *   "pages": [{"type": "arcana:text", ...}]       // optional
 * }
 * }</pre>
 *
 * Equal to any other entry with the same id.
 */
public record ResearchEntryImpl(ResourceLocation id, @Nullable Knowledge knowledge, Tab arcanumTab,
                                List<ResearchEntry> parents, List<EntryPage> pages, CoordinatePair coordinates,
                                ItemStack icon, Component researchName, Component researchText, boolean hidden,
                                boolean showWhenAnyParentUnlocked, boolean isSecret)
        implements ResearchEntry {

    public ResearchEntryImpl {
        parents = List.copyOf(parents);
        pages = List.copyOf(pages);
    }

    /** A file read but not yet linked: its tab, knowledge and parents are still ids. */
    public record Unlinked(ResourceLocation id, @Nullable ResourceLocation knowledge, ResourceLocation tab,
                           List<ResourceLocation> parents, List<EntryPage> pages, CoordinatePair coordinates,
                           ItemStack icon, Component name, Component description, boolean hidden,
                           boolean showWhenAnyParentUnlocked, boolean secret) {

        public static Unlinked read(ResourceLocation id, JsonObject json) {
            List<EntryPage> pages = new ArrayList<>();
            JsonArray pageArray = GsonHelper.getAsJsonArray(json, "pages", new JsonArray());
            for (int i = 0; i < pageArray.size(); i++) {
                try {
                    pages.add(EntryPages.read(GsonHelper.convertToJsonObject(pageArray.get(i), "page")));
                } catch (RuntimeException e) {
                    throw new JsonParseException("Page %d: %s".formatted(i, e.getMessage()), e);
                }
            }
            return new Unlinked(id, ResearchJson.optionalId(json, "knowledge"), ResearchJson.id(json, "tab"),
                    ResearchJson.ids(json, "parents"), pages,
                    new CoordinatePair(GsonHelper.getAsInt(json, "x"), GsonHelper.getAsInt(json, "y")),
                    ResearchJson.icon(json, "icon"), ResearchJson.component(json, "name"),
                    ResearchJson.component(json, "description"), GsonHelper.getAsBoolean(json, "hidden", false),
                    GsonHelper.getAsBoolean(json, "show_when_any_parent_unlocked", false),
                    GsonHelper.getAsBoolean(json, "secret", false));
        }

        public ResearchEntryImpl link(@Nullable Knowledge knowledge, Tab tab, List<ResearchEntry> parents) {
            return new ResearchEntryImpl(id, knowledge, tab, parents, pages, coordinates, icon, name, description,
                    hidden, showWhenAnyParentUnlocked, secret);
        }
    }

    @Override
    public ItemStack icon() {
        return icon.copy();
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("tab", arcanumTab.id().toString());
        if (knowledge != null) {
            json.addProperty("knowledge", knowledge.id().toString());
        }
        if (!parents.isEmpty()) {
            json.add("parents", ResearchJson.writeIds(parents.stream().map(ResearchEntry::id).toList()));
        }
        json.addProperty("x", coordinates.x());
        json.addProperty("y", coordinates.y());
        json.add("icon", ResearchJson.writeIcon(icon));
        json.add("name", ResearchJson.writeComponent(researchName));
        json.add("description", ResearchJson.writeComponent(researchText));
        json.addProperty("hidden", hidden);
        json.addProperty("show_when_any_parent_unlocked", showWhenAnyParentUnlocked);
        json.addProperty("secret", isSecret);
        if (!pages.isEmpty()) {
            JsonArray pageArray = new JsonArray();
            for (EntryPage page : pages) {
                JsonElement pageJson = page.serialize();
                pageArray.add(pageJson);
            }
            json.add("pages", pageArray);
        }
        return json;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ResearchEntry other && id.equals(other.id());
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "ResearchEntry[" + id + "]";
    }
}
