package io.pengudev.arcana.api.datagen.research;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.pengudev.arcana.api.datagen.research.trigger.ResearchTriggerModel;
import lombok.Getter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

@Getter
public class ResearchModel {
    private final ResourceLocation id;
    private final String name;
    private Component tooltip;
    private String tooltipString;
    private List<ResearchTriggerModel> triggers = new ArrayList<>();

    protected ResearchModel(ResourceLocation id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * Sets the research's tooltip
     * @param tooltip the tooltip to display
     */
    public ResearchModel withTooltip(Component tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    /**
     * Sets the research's tooltipString. Should be a translation key. If tooltip is set, tooltip's value will be used instead.
     * @param tooltipString the tooltipString to use.
     */
    public ResearchModel withTooltipString(String tooltipString) {
        this.tooltipString = tooltipString;
        return this;
    }

    /**
     * Adds a research trigger to this research
     * @param trigger the trigger to add
     */
    public ResearchModel withTrigger(ResearchTriggerModel trigger) {
        this.triggers.add(trigger);
        return this;
    }

    /**
     * Overrides any currently set triggers with the passed triggers
     * @param triggers the triggers to set
     */
    public ResearchModel setTriggers(ResearchTriggerModel... triggers) {
        this.triggers = new ArrayList<>(List.of(triggers));
        return this;
    }

    /**
     *
     * @param id the entry id e.g. {@code arcana:node_tapping}. The ID must be unique
     * @param name Should be a translation key
     */
    public static ResearchModel create(ResourceLocation id, String name) { return new ResearchModel(id, name); }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("name", this.name);
        if (this.tooltipString != null) {
            json.addProperty("tooltip", this.tooltipString);
        }
        if (this.tooltip != null) {
            json.addProperty("tooltip", Component.Serializer.toJson(this.tooltip));
        }

        if (!this.triggers.isEmpty()) {
            var triggerArray = new JsonArray();
            for (var trigger : this.triggers) {
                triggerArray.add(trigger.toJson());
            }
            json.add("triggers", triggerArray);
        }

        return json;
    }
}
