package io.pengudev.arcana.common.research;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Knowledge loaded from a datapack file:
 *
 * <pre>{@code
 * {
 *   "prerequisites": ["arcana:aspect_theory"],             // optional
 *   "aspects": [{"aspect": "arcana:fire", "amount": 4}],  // optional
 *   "complexity": 2                                       // optional, default 1
 * }
 * }</pre>
 *
 * Equal to any other knowledge with the same id.
 */
public record KnowledgeImpl(ResourceLocation id, List<Knowledge> preRequisite, AspectList aspects, int complexity)
        implements Knowledge {

    public KnowledgeImpl {
        preRequisite = List.copyOf(preRequisite);
    }

    /** A file read but not yet linked: its prerequisites are still ids. */
    public record Unlinked(ResourceLocation id, List<ResourceLocation> prerequisites, AspectList aspects,
                           int complexity) {

        public static Unlinked read(ResourceLocation id, JsonObject json) {
            AspectList aspects = json.has("aspects") ?
                    ResearchJson.decode(AspectList.CODEC, json.get("aspects"), "aspects") : AspectList.EMPTY;
            int complexity = GsonHelper.getAsInt(json, "complexity", 1);
            if (complexity < 0) {
                throw new com.google.gson.JsonParseException("'complexity' can't be negative");
            }
            return new Unlinked(id, ResearchJson.ids(json, "prerequisites"), aspects, complexity);
        }

        public KnowledgeImpl link(List<Knowledge> prerequisites) {
            return new KnowledgeImpl(id, prerequisites, aspects, complexity);
        }
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        if (!preRequisite.isEmpty()) {
            json.add("prerequisites", ResearchJson.writeIds(preRequisite.stream().map(Knowledge::id).toList()));
        }
        if (!aspects.isEmpty()) {
            json.add("aspects", ResearchJson.encode(AspectList.CODEC, aspects));
        }
        json.addProperty("complexity", complexity);
        return json;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Knowledge other && id.equals(other.id());
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public @NotNull String toString() {
        return "Knowledge[" + id + "]";
    }
}
