package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;

import net.minecraft.data.PackOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's item aspect values.
 *
 * <p>
 * Only raw materials need entries: anything crafted, smelted or cut from them (planks, sticks,
 * buckets, tools, blocks of ingots) gets its aspects worked out from its recipes.
 *
 * <p>
 * TODO: these are starter values to try out the system.
 */
public class ArcanaItemAspectProvider extends ItemAspectProvider {

    public ArcanaItemAspectProvider(PackOutput output) {
        super(output, Constants.MOD_ID);
    }

    @Override
    protected void addAspects() {
        file("vanilla")
                // Plants and wood
                .tag(ItemTags.LOGS, aspect(TREE, 8))
                .tag(ItemTags.SAPLINGS, aspect(TREE, 2), aspect(PLANT, 2), aspect(LIFE, 1))
                .tag(ItemTags.LEAVES, aspect(PLANT, 2))
                .tag(ItemTags.FLOWERS, aspect(PLANT, 2), aspect(SENSES, 1))
                .item(Items.WHEAT_SEEDS, aspect(SEEDS, 2), aspect(PLANT, 1))
                .item(Items.WHEAT, aspect(HARVEST, 4), aspect(PLANT, 2))

                // Earth
                .item(Items.DIRT, aspect(EARTH, 4))
                .item(Items.GRASS_BLOCK, aspect(EARTH, 4), aspect(PLANT, 1))
                .item(Items.STONE, aspect(EARTH, 4))
                .item(Items.COBBLESTONE, aspect(EARTH, 4), aspect(CHAOS, 1))
                .item(Items.SAND, aspect(EARTH, 2), aspect(CHAOS, 2))
                .item(Items.GRAVEL, aspect(EARTH, 2), aspect(CHAOS, 2))
                .item(Items.CLAY_BALL, aspect(EARTH, 2), aspect(WATER, 2))

                // Minerals
                .item(Items.COAL, aspect(FIRE, 8), aspect(ENERGY, 4))
                .item(Items.IRON_INGOT, aspect(METAL, 8))
                .item(Items.GOLD_INGOT, aspect(METAL, 8), aspect(GREED, 4))
                .item(Items.COPPER_INGOT, aspect(METAL, 6), aspect(EXCHANGE, 2))
                .item(Items.REDSTONE, aspect(ENERGY, 4), aspect(MACHINE, 1))
                .item(Items.LAPIS_LAZULI, aspect(SENSES, 4), aspect(MANA, 1))
                .item(Items.DIAMOND, aspect(CRYSTAL, 8), aspect(GREED, 8))
                .item(Items.EMERALD, aspect(CRYSTAL, 8), aspect(EXCHANGE, 8))
                .item(Items.QUARTZ, aspect(CRYSTAL, 4), aspect(NETHER, 2))

                // Liquids: the bucket's own aspects come from its recipe and are taken off when crafting
                .item(Items.WATER_BUCKET, aspect(WATER, 8))
                .item(Items.LAVA_BUCKET, aspect(FIRE, 8), aspect(EARTH, 4))

                // Mob drops
                .item(Items.STRING, aspect(FABRIC, 4), aspect(BEAST, 1))
                .item(Items.LEATHER, aspect(BEAST, 4), aspect(ARMOUR, 2))
                .item(Items.FEATHER, aspect(FLIGHT, 4), aspect(AIR, 2))
                .item(Items.BONE, aspect(DEATH, 4), aspect(UNDEAD, 2))
                .item(Items.ROTTEN_FLESH, aspect(FLESH, 4), aspect(UNDEAD, 2))
                .item(Items.GUNPOWDER, aspect(FIRE, 4), aspect(CHAOS, 4))
                .item(Items.ENDER_PEARL, aspect(ENDER, 8), aspect(JOURNEY, 4))
                .item(Items.SLIME_BALL, aspect(SLIME, 4), aspect(WATER, 2));
    }
}
