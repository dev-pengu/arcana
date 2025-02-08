package io.pengudev.arcana.api.datagen.research.trigger;


import com.google.gson.JsonObject;
import io.pengudev.arcana.api.ArcanaConstants;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@Getter
public class ItemResearchTriggerModel extends ResearchTriggerModel {
    private final ResourceLocation itemId;

    @Builder
    protected ItemResearchTriggerModel(ResourceLocation id, ResourceLocation itemId) {
        super(id, ArcanaConstants.Trigger.ITEM);
        this.itemId = itemId;
    }


    @Override
    public JsonObject toJson() {
        var json= super.toJson();
        json.addProperty("item_id", this.itemId.toString());
        return json;
    }

    public static class ItemResearchTriggerModelBuilder {

        public ItemResearchTriggerModelBuilder withItemStack(ItemStack stack) {
            this.itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            return this;
        }

        public ItemResearchTriggerModelBuilder withItem(Item item) {
            this.itemId = BuiltInRegistries.ITEM.getKey(item);
            return this;
        }
    }
}
