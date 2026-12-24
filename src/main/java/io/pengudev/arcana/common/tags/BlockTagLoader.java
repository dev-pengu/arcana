package io.pengudev.arcana.common.tags;

import io.pengudev.arcana.common.node.behaviour.HungryNode;

import net.minecraft.world.level.block.Block;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

public class BlockTagLoader {

    public static void init(RegistrateTagsProvider<Block> provider) {
        provider.addTag(HungryNode.IMMUNE);
    }
}
