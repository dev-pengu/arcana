package io.pengudev.arcana.common.tags;

import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.world.item.Item;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

public class ItemTagLoader {

    public static void init(RegistrateTagsProvider<Item> provider) {
        provider.addTag(CustomTags.ASPECT_CRYSTALS);
    }
}
