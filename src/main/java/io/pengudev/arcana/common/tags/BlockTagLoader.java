package io.pengudev.arcana.common.tags;

import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

import java.util.Arrays;

public class BlockTagLoader {

    public static void init(RegistrateTagsProvider<Block> provider) {
        create(provider, CustomTags.NODE_REPLACEABLE, Blocks.FERN, Blocks.TALL_GRASS, Blocks.LARGE_FERN,
                Blocks.DEAD_BUSH)
                .addTag(BlockTags.SMALL_FLOWERS)
                .addTag(BlockTags.TALL_FLOWERS);
        create(provider, CustomTags.CRUCIBLE_HEAT_SOURCES, Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.LAVA);
    }

    @SuppressWarnings("unchecked")
    private static ResourceKey<Block>[] keys(Block... blocks) {
        return Arrays.stream(blocks)
                .map(block -> BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow())
                .toArray(ResourceKey[]::new);
    }

    private static TagsProvider.TagAppender<Block> create(RegistrateTagsProvider<Block> provider, String tagName,
                                                          ResourceLocation... rls) {
        return create(provider, CustomTags.createBlockTag(tagName), rls);
    }

    public static TagsProvider.TagAppender<Block> create(RegistrateTagsProvider<Block> provider, TagKey<Block> tagKey,
                                                         Block... rls) {
        var builder = provider.addTag(tagKey);
        for (Block block : rls) {
            builder.addOptional(BuiltInRegistries.BLOCK.getKey(block));
        }
        return builder;
    }

    public static TagsProvider.TagAppender<Block> create(RegistrateTagsProvider<Block> provider, TagKey<Block> tagKey,
                                                         ResourceLocation... rls) {
        var builder = provider.addTag(tagKey);
        for (ResourceLocation rl : rls) {
            builder.addOptional(rl);
        }
        return builder;
    }
}
