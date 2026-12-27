package io.pengudev.arcana.common.tags;

import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

import java.util.List;

public class ItemTagLoader {

    public static void init(RegistrateTagsProvider<Item> provider) {
        provider.addTag(CustomTags.ASPECT_CRYSTALS);
        upgradeLevels(provider, CustomTags.PUMP_EFFICIENCY_UPGRADES, CustomTags.PUMP_EFFICIENCY_LEVELS);
        upgradeLevels(provider, CustomTags.PUMP_SPEED_UPGRADES, CustomTags.PUMP_SPEED_LEVELS);
    }

    private static void upgradeLevels(RegistrateTagsProvider<Item> provider, TagKey<Item> kind,
                                      List<TagKey<Item>> levels) {
        var all = provider.addTag(kind);
        for (TagKey<Item> level : levels) {
            provider.addTag(level);
            all.addTag(level);
        }
    }
}
