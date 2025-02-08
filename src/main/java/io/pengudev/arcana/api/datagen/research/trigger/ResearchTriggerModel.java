package io.pengudev.arcana.api.datagen.research.trigger;

import com.google.gson.JsonObject;
import lombok.Getter;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

@Getter
public abstract class ResearchTriggerModel {
    protected ResourceLocation id;
    protected ResourceLocation type;

    protected ResearchTriggerModel(ResourceLocation id, ResourceLocation type) {
        this.type = type;
        this.id = Objects.requireNonNull(id);
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", type.toString());
        return json;
    }
}
