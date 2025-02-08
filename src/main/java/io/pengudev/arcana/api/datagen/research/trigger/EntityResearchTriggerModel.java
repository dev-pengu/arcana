package io.pengudev.arcana.api.datagen.research.trigger;

import com.google.gson.JsonObject;
import io.pengudev.arcana.api.ArcanaConstants;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

@Getter
public class EntityResearchTriggerModel extends ResearchTriggerModel {
    private final ResourceLocation entityTypeId;

    @Builder
    protected EntityResearchTriggerModel(ResourceLocation id, ResourceLocation entityTypeId) {
        super(id, ArcanaConstants.Trigger.ENTITY);
        this.entityTypeId = entityTypeId;
    }

    @Override
    public JsonObject toJson() {
        var json = super.toJson();
        json.addProperty("entity_type_id", entityTypeId.toString());
        return json;
    }

    public static class EntityResearchTriggerModelBuilder {

        public EntityResearchTriggerModelBuilder withEntityType(EntityType<?> entityType) {
            this.entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
            return this;
        }

        public EntityResearchTriggerModelBuilder withEntity(Entity entity) {
            this.entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            return this;
        }
    }
}
