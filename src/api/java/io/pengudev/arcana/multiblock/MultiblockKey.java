package io.pengudev.arcana.multiblock;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * What one character of a {@link Multiblock}'s pattern stands for. {@link #block} and {@link #tag}
 * cover most needs, and ignore block state properties, so a block placed facing any way counts.
 * Implement it for anything else, such as a block with a particular property.
 */
public interface MultiblockKey {

    static MultiblockKey block(Supplier<? extends Block> block) {
        return new Single(block);
    }

    static MultiblockKey tag(ResourceLocation tag) {
        return new Tagged(TagKey.create(Registries.BLOCK, tag));
    }

    /** Whether the block in the world fits this key. */
    boolean matches(BlockState state);

    /** The states to draw for it, in turn if more than one: its block, or each block in its tag. */
    List<BlockState> displayStates();

    /** What it's called, for the arcanum's list of what a multiblock needs. */
    Component name();

    record Single(Supplier<? extends Block> block) implements MultiblockKey {

        @Override
        public boolean matches(BlockState state) {
            return state.is(block.get());
        }

        @Override
        public List<BlockState> displayStates() {
            return List.of(block.get().defaultBlockState());
        }

        @Override
        public Component name() {
            return block.get().getName();
        }
    }

    record Tagged(TagKey<Block> tag) implements MultiblockKey {

        @Override
        public boolean matches(BlockState state) {
            return state.is(tag);
        }

        @Override
        public List<BlockState> displayStates() {
            List<BlockState> states = new ArrayList<>();
            for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                states.add(holder.value().defaultBlockState());
            }
            return states;
        }

        @Override
        public Component name() {
            List<BlockState> states = displayStates();
            return states.isEmpty() ? Component.literal("#" + tag.location()) : states.get(0).getBlock().getName();
        }
    }
}
