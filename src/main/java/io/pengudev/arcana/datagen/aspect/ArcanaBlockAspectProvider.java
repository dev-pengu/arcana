package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;

import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's aspect values for vanilla blocks with no item form: the research points a player gets for
 * scanning them.
 *
 * <p>
 * TODO: these are starter values to try out scanning.
 */
public class ArcanaBlockAspectProvider extends BlockAspectProvider {

    public ArcanaBlockAspectProvider(PackOutput output) {
        super(output, Constants.MOD_ID);
    }

    @Override
    protected void addAspects() {
        file("vanilla")
                .tag(BlockTags.FIRE, aspect(FIRE, 4))
                .block(Blocks.SOUL_FIRE, aspect(FIRE, 3), aspect(SPIRIT, 2))
                .block(Blocks.WATER, aspect(WATER, 4))
                .block(Blocks.LAVA, aspect(FIRE, 3), aspect(EARTH, 2))
                .block(Blocks.NETHER_PORTAL, aspect(NETHER, 4), aspect(JOURNEY, 2), aspect(MANA, 1))
                .block(Blocks.END_PORTAL, aspect(ENDER, 4), aspect(JOURNEY, 2), aspect(MANA, 2))
                .block(Blocks.END_GATEWAY, aspect(ENDER, 3), aspect(JOURNEY, 3), aspect(MANA, 2));
    }
}
