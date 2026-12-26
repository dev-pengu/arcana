package io.pengudev.arcana.datagen.recipe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlchemyRecipeProvider extends ArcanaRecipeProvider {

    public AlchemyRecipeProvider(PackOutput packOutput) {
        super(packOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
        alchemy(Items.SPRUCE_LOG)
                .aspect(ArcanaAspects.TREE, 4)
                .catalyst(ItemTags.LOGS)
                .knowledge(Constants.resource("aspect_theory"))
                .save(consumer);
    }

    @Override
    public String getName() {
        return "Arcana alchemy recipes";
    }
}
