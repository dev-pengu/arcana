package io.pengudev.arcana.common.tags;

import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

import java.util.Arrays;

public class BlockTagLoader {

    public static void init(RegistrateTagsProvider<Block> provider) {
        provider.addTag(CustomTags.HUNGRY_NODE_IMMUNE);
        provider.addTag(CustomTags.NODE_REPLACEABLE)
                .add(keys(Blocks.GRASS, Blocks.FERN, Blocks.TALL_GRASS, Blocks.LARGE_FERN, Blocks.DEAD_BUSH))
                .addTag(BlockTags.SMALL_FLOWERS)
                .addTag(BlockTags.TALL_FLOWERS);
        provider.addTag(CustomTags.CRUCIBLE_HEAT_SOURCES)
                .add(keys(Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.LAVA));
    }

    @SuppressWarnings("unchecked")
    private static ResourceKey<Block>[] keys(Block... blocks) {
        return Arrays.stream(blocks)
                .map(block -> BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow())
                .toArray(ResourceKey[]::new);
    }
}
