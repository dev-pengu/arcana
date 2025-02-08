package io.pengudev.arcana.api.datagen.research.scan;

import com.google.gson.JsonObject;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.essence.EssenceList;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@Getter
public class ItemScanResultModel extends ScanResultModel {
    private final ResourceLocation itemId;

    @Builder
    public ItemScanResultModel(ResourceLocation id, ResourceLocation itemId, EssenceList essenceList) {
        super(id, ArcanaConstants.Scan.ITEM, essenceList);
        this.itemId = itemId;
    }

    @Override
    public JsonObject toJson() {
        var json= super.toJson();
        json.addProperty("item_id", this.itemId.toString());
        return json;
    }

    public static class ItemScanResultModelBuilder {

        public ItemScanResultModelBuilder withItemStack(ItemStack stack) {
            this.itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            return this;
        }

        public ItemScanResultModelBuilder withItem(Item item) {
            this.itemId = BuiltInRegistries.ITEM.getKey(item);
            return this;
        }
    }
}
