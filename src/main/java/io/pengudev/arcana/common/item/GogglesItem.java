package io.pengudev.arcana.common.item;

import io.pengudev.arcana.Constants;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class GogglesItem extends RevealerHelmetItem {

    public static final TagKey<Item> CURIOS_HEAD = TagKey.create(Registries.ITEM,
            Constants.resource("curios", "head"));

    public static final String WORN_TEXTURE = Constants.MOD_ID + ":textures/item/research_goggles_model.png";

    public GogglesItem(Properties properties) {
        super(properties, WORN_TEXTURE);
    }
}
