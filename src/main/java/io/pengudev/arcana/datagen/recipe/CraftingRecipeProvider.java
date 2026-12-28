package io.pengudev.arcana.datagen.recipe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class CraftingRecipeProvider extends ArcanaRecipeProvider {

    public CraftingRecipeProvider(PackOutput packOutput) {
        super(packOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
        scribingTools(consumer);
        SpecialRecipeBuilder.special(ArcanaRecipes.FILTERED_LABEL.get())
                .save(consumer, Constants.resource("filtered_jar_label").toString());
        // TODO update to greatwood once added
        shaped(ArcanaBlocks.TABLE.get(), 1, ItemTags.PLANKS)
                .pattern("SSS")
                .pattern("P P")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .save(consumer);
    }

    private static void scribingTools(Consumer<FinishedRecipe> consumer) {
        shapeless(ArcanaItems.SCRIBING_TOOLS.get(), Items.INK_SAC)
                .requires(Tags.Items.FEATHERS)
                .requires(Items.INK_SAC)
                .requires(Items.GLASS_BOTTLE)
                .save(consumer);
        shapeless(ArcanaItems.SCRIBING_TOOLS.get(), ArcanaItems.SCRIBING_TOOLS.get())
                .requires(ArcanaItems.SCRIBING_TOOLS.get())
                .requires(Items.INK_SAC)
                .save(consumer, Constants.resource("scribing_tools_refill"));
    }

    @Override
    public String getName() {
        return "Arcana crafting recipes";
    }
}
