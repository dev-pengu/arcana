package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Met once every one of its triggers is met, in any order:
 *
 * <pre>{@code
 * {"type": "arcana:all_of", "triggers": [
 *     {"type": "arcana:scan", "item": "minecraft:blaze_rod"},
 *     {"type": "arcana:advancement", "advancement": "minecraft:nether/find_fortress"}
 * ]}
 * }</pre>
 *
 * The arcanum lists each of them on its own line.
 *
 * @param triggers the triggers that must all be met
 */
public record AllOfTrigger(List<KnowledgeTrigger> triggers) implements CompositeTrigger {

    public static final ResourceLocation TYPE = Constants.resource("all_of");

    public AllOfTrigger {
        triggers = List.copyOf(triggers);
    }

    public static AllOfTrigger of(KnowledgeTrigger... triggers) {
        return new AllOfTrigger(List.of(triggers));
    }

    public static AllOfTrigger read(ResourceLocation type, JsonObject json) {
        return new AllOfTrigger(CompositeTrigger.readTriggers(type, json));
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean isMet(Player player) {
        for (KnowledgeTrigger trigger : triggers) {
            if (!trigger.isMet(player)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<KnowledgeTrigger> parts() {
        List<KnowledgeTrigger> parts = new ArrayList<>();
        triggers.forEach(trigger -> parts.addAll(trigger.parts()));
        return parts;
    }

    @Override
    public @Nullable Component description() {
        return joinDescriptions(TriggerText.AND::get);
    }

    @Override
    public JsonObject serialize() {
        return serializeTriggers();
    }
}
