package io.pengudev.arcana.common.item;

import io.pengudev.arcana.Constants;

public class GogglesItem extends RevealerHelmetItem {

    public static final String WORN_TEXTURE = Constants.MOD_ID + ":textures/item/research_goggles_model.png";

    public GogglesItem(Properties properties) {
        super(properties, WORN_TEXTURE);
    }
}
