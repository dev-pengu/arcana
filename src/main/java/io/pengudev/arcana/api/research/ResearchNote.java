package io.pengudev.arcana.api.research;

import com.google.gson.JsonObject;
import io.pengudev.arcana.api.essence.Essence;
import io.pengudev.arcana.api.essence.EssenceStack;
import io.pengudev.arcana.api.registry.ArcanaRegistries;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.ArrayUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Getter
@Accessors(chain = true)
public class ResearchNote {
    private final ResourceLocation id;
    private final String name;
    private final Component tooltip;
    private List<ResearchTrigger<?>> triggers;

    private final List<EssenceStack> tags;
    public ResearchNote(ResourceLocation id, String name, Component tooltip) {
        this.id = id;
        this.name = name;
        this.tooltip = tooltip;
        this.tags = new ArrayList<>();
    }

    public ResearchNote addResearchTrigger(ResearchTrigger<?> trigger) {
        if (this.triggers == null) {
            this.triggers = new ArrayList<>();
        }
        triggers.add(trigger);
        return this;
    }

    public ResearchNote setResearchTriggers(ResearchTrigger<?>... triggers) {
        this.triggers = new ArrayList<>(Arrays.asList(triggers));
        return this;
    }

    public Component getDisplayName() {
        return Component.translatable(getDisplayId());
    }

    public String getDisplayId() {
        return Util.makeDescriptionId("research.name", id);
    }

    public Essence getResearchPrimaryTag() {
        if (this.tags != null) {
            return tags.stream().sorted(Comparator.comparingInt(EssenceStack::getAmount))
                    .map(EssenceStack::getEssence)
                    .findFirst()
                    .orElse(null);

        }
        return null;
    }

    public static ResearchNote fromJson(ResourceLocation id, JsonObject json) {
        Component tooltip = null;
        if (json.has("tooltip")) {
            var tooltipElement = json.get("tooltip");
            if (tooltipElement.isJsonPrimitive()) {
                tooltip = Component.translatable(tooltipElement.getAsString());
            } else {
                tooltip = Component.Serializer.fromJson(tooltipElement);
            }
        }
        String name = GsonHelper.getAsString(json, "name");
    }

    public static ResearchNote fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {

    }

    public void toNetwork(FriendlyByteBuf buf) {

    }
}
