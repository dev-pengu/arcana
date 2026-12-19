package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BinaryOperator;

/** A trigger made of others, listed in its {@code "triggers"}: {@link AllOfTrigger} and {@link AnyOfTrigger}. */
public interface CompositeTrigger extends KnowledgeTrigger {

    List<KnowledgeTrigger> triggers();

    /** Reads the {@code "triggers"} list, which can't be empty. */
    static List<KnowledgeTrigger> readTriggers(ResourceLocation type, JsonObject json) {
        JsonArray array = GsonHelper.getAsJsonArray(json, "triggers");
        if (array.isEmpty()) {
            throw new JsonParseException("'%s' needs at least one trigger in 'triggers'".formatted(type));
        }
        List<KnowledgeTrigger> triggers = new ArrayList<>();
        for (JsonElement element : array) {
            triggers.add(KnowledgeTriggers.read(GsonHelper.convertToJsonObject(element, "trigger")));
        }
        return List.copyOf(triggers);
    }

    default JsonObject serializeTriggers() {
        JsonObject json = new JsonObject();
        json.addProperty("type", type().toString());
        JsonArray array = new JsonArray();
        triggers().forEach(trigger -> array.add(trigger.serialize()));
        json.add("triggers", array);
        return json;
    }

    /**
     * Joins the descriptions of the triggers, two at a time, leaving out any with none. Null if none
     * of them has one.
     */
    default @Nullable Component joinDescriptions(BinaryOperator<Component> join) {
        Component joined = null;
        for (KnowledgeTrigger trigger : triggers()) {
            Component description = trigger.description();
            if (description != null) {
                joined = joined == null ? description : join.apply(joined, description);
            }
        }
        return joined;
    }
}
