package io.pengudev.arcana.common.research;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.aspect.WholeAspects;
import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Knowledge loaded from a datapack file:
 *
 * <pre>{@code
 * {
 *   "prerequisites": ["arcana:aspect_theory"],             // optional
 *   "aspects": [{"aspect": "arcana:fire", "amount": 4}],  // optional; whole amounts
 *   "complexity": 2,                                      // optional, default 1
 *   "unlock": "research",                                 // optional: automatic, research (default) or purchase
 *   "milestone": false,                                   // optional
 *   "trigger": {"type": "arcana:scan", "item": "minecraft:amethyst_shard"}  // optional
 * }
 * }</pre>
 *
 * Equal to any other knowledge with the same id.
 */
public record KnowledgeImpl(ResourceLocation id, List<Knowledge> preRequisite, AspectList aspects,
                            int complexity,
                            UnlockMethod unlockMethod, boolean milestone, @Nullable KnowledgeTrigger trigger)
        implements Knowledge {

    public KnowledgeImpl {
        preRequisite = List.copyOf(preRequisite);
    }

    /** A file read but not yet linked: its prerequisites are still ids. */
    public record Unlinked(ResourceLocation id, List<ResourceLocation> prerequisites, AspectList aspects,
                           int complexity, UnlockMethod unlockMethod, boolean milestone,
                           @Nullable KnowledgeTrigger trigger) {

        public static Unlinked read(ResourceLocation id, JsonObject json) {
            AspectList aspects = json.has("aspects") ?
                    WholeAspects.roundUp(ResearchJson.decode(AspectList.CODEC, json.get("aspects"), "aspects"),
                            "Knowledge " + id) :
                    AspectList.EMPTY;
            int complexity = GsonHelper.getAsInt(json, "complexity", 1);
            if (complexity < 0) {
                throw new com.google.gson.JsonParseException("'complexity' can't be negative");
            }
            String unlock = GsonHelper.getAsString(json, "unlock", UnlockMethod.RESEARCH.serializedName());
            UnlockMethod method = UnlockMethod.byName(unlock);
            if (method == null) {
                throw new com.google.gson.JsonParseException(
                        "'unlock' must be automatic, research or purchase, not '%s'".formatted(unlock));
            }
            return new Unlinked(id, ResearchJson.ids(json, "prerequisites"), aspects, complexity, method,
                    GsonHelper.getAsBoolean(json, "milestone", false),
                    json.has("trigger") ?
                            KnowledgeTriggers.read(GsonHelper.getAsJsonObject(json, "trigger")) : null);
        }

        public KnowledgeImpl link(List<Knowledge> prerequisites) {
            return new KnowledgeImpl(id, prerequisites, aspects, complexity, unlockMethod, milestone, trigger);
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
        json.addProperty("unlock", unlockMethod.serializedName());
        if (milestone) {
            json.addProperty("milestone", true);
        }
        if (trigger != null) {
            json.add("trigger", trigger.serialize());
        }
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
