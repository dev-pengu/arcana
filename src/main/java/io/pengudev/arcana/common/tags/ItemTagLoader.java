package io.pengudev.arcana.common.tags;

import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

public class ItemTagLoader {

    public static void init(RegistrateTagsProvider<Item> provider) {
        create(provider, CustomTags.CRYSTALLIZATION_CATALYST, Items.QUARTZ, Items.LAPIS_LAZULI);
    }

    private static TagsProvider.TagAppender<Item> create(RegistrateTagsProvider<Item> provider, String tagName,
                                                         ResourceLocation... rls) {
        return create(provider, CustomTags.createItemTag(tagName), rls);
    }

    public static TagsProvider.TagAppender<Item> create(RegistrateTagsProvider<Item> provider, TagKey<Item> tagKey,
                                                        ResourceLocation... rls) {
        var builder = provider.addTag(tagKey);
        for (ResourceLocation rl : rls) {
            builder.addOptional(rl);
        }
        return builder;
    }

    public static TagsProvider.TagAppender<Item> create(RegistrateTagsProvider<Item> provider, TagKey<Item> tagKey,
                                                        TagEntry... tagEntries) {
        var builder = provider.addTag(tagKey);
        for (var entry : tagEntries) {
            builder.add(entry);
        }
        return builder;
    }

    public static TagsProvider.TagAppender<Item> create(RegistrateTagsProvider<Item> provider, TagKey<Item> tagKey,
                                                        Item... rls) {
        var builder = provider.addTag(tagKey);
        for (Item item : rls) {
            builder.add(BuiltInRegistries.ITEM.getResourceKey(item).get());
        }
        return builder;
    }
}
