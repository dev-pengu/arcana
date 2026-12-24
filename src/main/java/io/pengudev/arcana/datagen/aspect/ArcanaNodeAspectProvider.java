package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;

import net.minecraft.data.PackOutput;
import net.minecraft.tags.BiomeTags;
import net.minecraftforge.common.Tags;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's node aspect weights. Every node can get any primal. Biomes lean toward the aspects that suit them,
 * deserts toward fire, oceans toward water, and node types toward their own nature: eldritch nodes toward
 * chaos and darkness.
 */
public class ArcanaNodeAspectProvider extends NodeAspectProvider {

    public ArcanaNodeAspectProvider(PackOutput output) {
        super(output, Constants.MOD_ID);
    }

    @Override
    protected void addWeights() {
        NodeAspectProvider.FileBuilder file = file("default");
        for (Aspect primal : new Aspect[] { AIR, CHAOS, FIRE, EARTH, ORDER, WATER }) {
            file.base(primal, 10);
        }

        file.biome(Tags.Biomes.IS_HOT, FIRE, 15)
                .biome(Tags.Biomes.IS_DESERT, FIRE, 25)
                .biome(BiomeTags.IS_BADLANDS, FIRE, 15)
                .biome(BiomeTags.IS_BADLANDS, EARTH, 10)
                .biome(BiomeTags.IS_SAVANNA, FIRE, 10)
                .biome(BiomeTags.IS_SAVANNA, AIR, 5)

                .biome(Tags.Biomes.IS_COLD, ICE, 8)
                .biome(Tags.Biomes.IS_SNOWY, ICE, 12)
                .biome(Tags.Biomes.IS_SNOWY, WATER, 5)

                .biome(BiomeTags.IS_OCEAN, WATER, 25)
                .biome(BiomeTags.IS_DEEP_OCEAN, WATER, 10)
                .biome(BiomeTags.IS_RIVER, WATER, 15)
                .biome(BiomeTags.IS_BEACH, WATER, 10)
                .biome(BiomeTags.IS_BEACH, EARTH, 5)
                .biome(Tags.Biomes.IS_WET, WATER, 5)
                .biome(Tags.Biomes.IS_SWAMP, WATER, 10)
                .biome(Tags.Biomes.IS_SWAMP, VENOM, 6)
                .biome(Tags.Biomes.IS_SWAMP, SLIME, 4)

                .biome(BiomeTags.IS_FOREST, EARTH, 8)
                .biome(BiomeTags.IS_FOREST, PLANT, 8)
                .biome(BiomeTags.IS_FOREST, TREE, 6)
                .biome(BiomeTags.IS_TAIGA, EARTH, 8)
                .biome(BiomeTags.IS_TAIGA, TREE, 5)
                .biome(BiomeTags.IS_JUNGLE, PLANT, 10)
                .biome(BiomeTags.IS_JUNGLE, LIFE, 8)
                .biome(BiomeTags.IS_JUNGLE, BEAST, 6)
                .biome(Tags.Biomes.IS_LUSH, LIFE, 5)
                .biome(Tags.Biomes.IS_PLAINS, AIR, 10)
                .biome(Tags.Biomes.IS_PLAINS, PLANT, 5)
                .biome(Tags.Biomes.IS_MUSHROOM, EARTH, 10)
                .biome(Tags.Biomes.IS_MUSHROOM, LIFE, 6)

                .biome(BiomeTags.IS_MOUNTAIN, AIR, 15)
                .biome(BiomeTags.IS_MOUNTAIN, EARTH, 10)
                .biome(Tags.Biomes.IS_PEAK, AIR, 10)
                .biome(BiomeTags.IS_HILL, AIR, 5)
                .biome(BiomeTags.IS_HILL, EARTH, 5)

                .biome(Tags.Biomes.IS_MAGICAL, MANA, 10)
                .biome(Tags.Biomes.IS_MAGICAL, AURA, 10)
                .biome(Tags.Biomes.IS_SPOOKY, DARKNESS, 8)
                .biome(Tags.Biomes.IS_SPOOKY, DEATH, 6)
                .biome(Tags.Biomes.IS_DEAD, DEATH, 10)
                .biome(Tags.Biomes.IS_DEAD, CHAOS, 10)
                .biome(Tags.Biomes.IS_WASTELAND, CHAOS, 10)
                .biome(Tags.Biomes.IS_UNDERGROUND, EARTH, 15)
                .biome(Tags.Biomes.IS_UNDERGROUND, DARKNESS, 6)

                .biome(BiomeTags.IS_NETHER, FIRE, 30)
                .biome(BiomeTags.IS_NETHER, NETHER, 15)
                .biome(BiomeTags.IS_NETHER, CHAOS, 10)
                .biome(BiomeTags.IS_END, ENDER, 15)
                .biome(BiomeTags.IS_END, VACUUM, 10)
                .biome(BiomeTags.IS_END, ELDRITCH, 5);

        file.type(ArcanaNodeTypes.ELDRITCH, CHAOS, 40)
                .type(ArcanaNodeTypes.ELDRITCH, DARKNESS, 15)
                .type(ArcanaNodeTypes.ELDRITCH, DEATH, 10)
                .type(ArcanaNodeTypes.ELDRITCH, VACUUM, 5)
                .type(ArcanaNodeTypes.ELDRITCH, ORDER, -5)

                .type(ArcanaNodeTypes.TAINTED, TAINT, 30)
                .type(ArcanaNodeTypes.TAINTED, CHAOS, 15)

                .type(ArcanaNodeTypes.PURE, ORDER, 30)
                .type(ArcanaNodeTypes.PURE, LIFE, 10)
                .type(ArcanaNodeTypes.PURE, HEAL, 5)
                .type(ArcanaNodeTypes.PURE, CHAOS, -5)

                .type(ArcanaNodeTypes.HUNGRY, HUNGER, 20)
                .type(ArcanaNodeTypes.HUNGRY, VACUUM, 15)

                .type(ArcanaNodeTypes.UNSTABLE, CHAOS, 20)
                .type(ArcanaNodeTypes.UNSTABLE, ENERGY, 10);
    }
}
