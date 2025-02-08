package io.pengudev.arcana.api.datagen.research.scan;

import com.google.gson.JsonObject;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.essence.EssenceList;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

@Getter
public class EntityScanResultModel extends ScanResultModel {
    private final ResourceLocation entityTypeId;

    @Builder
    public EntityScanResultModel(ResourceLocation id, ResourceLocation entityTypeId, EssenceList essenceList) {
        super(id, ArcanaConstants.Scan.ENTITY, essenceList);
        this.entityTypeId = entityTypeId;
    }

    @Override
    public JsonObject toJson() {
        var json = super.toJson();
        json.addProperty("entity_type_id", entityTypeId.toString());
        return json;
    }

    public static class EntityScanResultModelBuilder {

        public EntityScanResultModelBuilder withEntityType(EntityType<?> entityType) {
            this.entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
            return this;
        }

        public EntityScanResultModelBuilder withEntity(Entity entity) {
            this.entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            return this;
        }
    }
}
