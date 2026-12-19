package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Met once any one of its triggers is met:
 *
 * <pre>{@code
 * {"type": "arcana:any_of", "triggers": [
 *     {"type": "arcana:advancement", "advancement": "minecraft:story/enter_the_nether"},
 *     {"type": "arcana:scan", "item": "minecraft:blaze_rod"}
 * ]}
 * }</pre>
 *
 * The arcanum shows it on one line, its triggers joined with "or".
 *
 * @param triggers the triggers of which one must be met
 */
public record AnyOfTrigger(List<KnowledgeTrigger> triggers) implements CompositeTrigger {

    public static final ResourceLocation TYPE = Constants.resource("any_of");

    public AnyOfTrigger {
        triggers = List.copyOf(triggers);
    }

    public static AnyOfTrigger of(KnowledgeTrigger... triggers) {
        return new AnyOfTrigger(List.of(triggers));
    }

    public static AnyOfTrigger read(ResourceLocation type, JsonObject json) {
        return new AnyOfTrigger(CompositeTrigger.readTriggers(type, json));
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean isMet(Player player) {
        for (KnowledgeTrigger trigger : triggers) {
            if (trigger.isMet(player)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @Nullable Component description() {
        return joinDescriptions(TriggerText.OR::get);
    }

    @Override
    public JsonObject serialize() {
        return serializeTriggers();
    }
}
