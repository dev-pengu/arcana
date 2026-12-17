package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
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
 *   "triggered": false                                    // optional
 * }
 * }</pre>
 *
 * Equal to any other knowledge with the same id.
 */
public record KnowledgeImpl(ResourceLocation id, List<Knowledge> preRequisite, AspectList aspects,
                            int complexity,
                            UnlockMethod unlockMethod, boolean milestone, boolean triggered)
        implements Knowledge {

    public KnowledgeImpl {
        preRequisite = List.copyOf(preRequisite);
    }

    /** A file read but not yet linked: its prerequisites are still ids. */
    public record Unlinked(ResourceLocation id, List<ResourceLocation> prerequisites, AspectList aspects,
                           int complexity, UnlockMethod unlockMethod, boolean milestone, boolean triggered) {

        public static Unlinked read(ResourceLocation id, JsonObject json) {
            AspectList aspects = json.has("aspects") ?
                    wholeAmounts(id, ResearchJson.decode(AspectList.CODEC, json.get("aspects"), "aspects")) :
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
                    GsonHelper.getAsBoolean(json, "triggered", false));
        }

        /**
         * Returns the cost with every amount a whole number. Research points only come whole, so a
         * fraction is rounded up, with a warning naming the knowledge and the aspect.
         */
        static AspectList wholeAmounts(ResourceLocation id, AspectList aspects) {
            boolean whole = true;
            List<AspectStack> rounded = new ArrayList<>();
            for (AspectStack stack : aspects) {
                float amount = stack.getAmount();
                if (amount != Math.ceil(amount)) {
                    ArcanaMod.log().warn("Knowledge {} costs {} {}, which isn't a whole number: rounding it up to {}",
                            id, amount, stack.getAspect().id(), (int) Math.ceil(amount));
                    whole = false;
                }
                rounded.add(new AspectStack(stack.getAspect(), (float) Math.ceil(amount)));
            }
            return whole ? aspects : AspectList.of(rounded);
        }

        public KnowledgeImpl link(List<Knowledge> prerequisites) {
            return new KnowledgeImpl(id, prerequisites, aspects, complexity, unlockMethod, milestone, triggered);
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
        if (triggered) {
            json.addProperty("triggered", true);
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
