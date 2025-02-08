package io.pengudev.arcana.api.datagen;

import io.pengudev.arcana.api.ArcanaApi;
import io.pengudev.arcana.api.datagen.research.trigger.EntityResearchTriggerModel;
import io.pengudev.arcana.api.datagen.research.trigger.EssenceResearchTriggerModel;
import io.pengudev.arcana.api.datagen.research.trigger.ItemResearchTriggerModel;
import net.minecraft.resources.ResourceLocation;

public class ResearchTriggerHelper {
    public ItemResearchTriggerModel item(ResourceLocation itemId) {
        return ItemResearchTriggerModel.builder()
                .itemId(itemId)
                .id(ArcanaApi.arcanaRl(itemId.getPath()))
                .build();
    }

    public ItemResearchTriggerModel.ItemResearchTriggerModelBuilder itemBuilder(ResourceLocation itemId) {
        return ItemResearchTriggerModel.builder().itemId(itemId);
    }

    public EntityResearchTriggerModel entity(ResourceLocation entityTypeId) {
        return EntityResearchTriggerModel.builder()
                .entityTypeId(entityTypeId)
                .id(ArcanaApi.arcanaRl(entityTypeId.getPath()))
                .build();
    }

    public EntityResearchTriggerModel.EntityResearchTriggerModelBuilder entityBuilder(ResourceLocation entityTypeId) {
        return EntityResearchTriggerModel.builder()
                .entityTypeId(entityTypeId);
    }

    public EssenceResearchTriggerModel essence(String essenceKey) {
        return EssenceResearchTriggerModel.builder()
                .essence(essenceKey)
                .id(ArcanaApi.arcanaRl(essenceKey))
                .build();
    }

    public EssenceResearchTriggerModel.EssenceResearchTriggerModelBuilder essenceBuilder(String essenceKey) {
        return EssenceResearchTriggerModel.builder()
                .essence(essenceKey);
    }
}
