package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.Constants;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The aspect tables read with {@link RegistryAspects}. Item and entity aspects have their own
 * classes.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AspectTables {

    public static final String BLOCK_DIRECTORY = "arcana/block_aspects";
    public static final String POTION_DIRECTORY = "arcana/potion_aspects";
    public static final String ENCHANTMENT_DIRECTORY = "arcana/enchantment_aspects";

    /**
     * The aspects of blocks with no item form, such as fire, water or a nether portal. Scanning a
     * block that has an item form scans its item, which gets its aspects from the item aspect files,
     * so entries for such blocks are ignored with a warning.
     */
    public static final RegistryAspects<Block> BLOCKS = new RegistryAspects<>(Constants.resource("block"),
            "block aspect", BLOCK_DIRECTORY, BuiltInRegistries.BLOCK, Registries.BLOCK, AspectTables::hasItemForm,
            "blocks with an item form scan as their item, so use the item aspect files for them");

    /** The aspects of potion types, the part a potion, splash or lingering potion or tipped arrow carries. */
    public static final RegistryAspects<Potion> POTIONS = new RegistryAspects<>(Constants.resource("potion"),
            "potion aspect", POTION_DIRECTORY, BuiltInRegistries.POTION, Registries.POTION, null, "");

    /** The aspects of enchantments, at any level, the parts enchanted items and books carry. */
    public static final RegistryAspects<Enchantment> ENCHANTMENTS = new RegistryAspects<>(
            Constants.resource("enchantment"), "enchantment aspect", ENCHANTMENT_DIRECTORY,
            BuiltInRegistries.ENCHANTMENT, Registries.ENCHANTMENT, null, "");

    public static final List<RegistryAspects<?>> ALL = List.of(BLOCKS, POTIONS, ENCHANTMENTS);

    /** Whether a block has an item form, so it scans as its item and block entries don't apply. */
    public static boolean hasItemForm(Block block) {
        return block.asItem() != Items.AIR;
    }

    public static @Nullable RegistryAspects<?> byId(ResourceLocation id) {
        for (RegistryAspects<?> table : ALL) {
            if (table.id().equals(id)) {
                return table;
            }
        }
        return null;
    }
}
