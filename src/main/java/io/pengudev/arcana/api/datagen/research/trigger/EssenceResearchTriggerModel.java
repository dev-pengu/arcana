package io.pengudev.arcana.api.datagen.research.trigger;

import com.google.gson.JsonObject;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.essence.Essence;
import io.pengudev.arcana.api.essence.EssenceStack;
import io.pengudev.arcana.api.registry.ArcanaRegistries;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.resources.ResourceLocation;

@Getter
public class EssenceResearchTriggerModel extends ResearchTriggerModel{
    private final String essence;

    @Builder
    protected EssenceResearchTriggerModel(ResourceLocation id, String essence) {
        super(id, ArcanaConstants.Trigger.ESSENCE);
        this.essence = essence;

    }

    @Override
    public JsonObject toJson() {
        var json = super.toJson();
        json.addProperty("essence", essence);
        return json;
    }

    public static class EssenceResearchTriggerModelBuilder {

        public EssenceResearchTriggerModelBuilder withEssenceStack(EssenceStack essenceStack) {
            this.essence = ArcanaRegistries.ESSENCE.getKey(essenceStack.getEssence());
            return this;
        }

        public EssenceResearchTriggerModelBuilder withEssence(Essence essence) {
            this.essence = ArcanaRegistries.ESSENCE.getKey(essence);
            return this;
        }
    }
}
