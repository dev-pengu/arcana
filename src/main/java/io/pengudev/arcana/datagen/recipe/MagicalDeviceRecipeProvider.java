package io.pengudev.arcana.datagen.recipe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraftforge.common.Tags.Items;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class MagicalDeviceRecipeProvider extends ArcanaRecipeProvider {

    public MagicalDeviceRecipeProvider(PackOutput packOutput) {
        super(packOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
        arcaneShaped(ArcanaItems.GOGGLES_OF_REVEALING.get())
                .vis(ArcanaAspects.AIR, 5)
                .vis(ArcanaAspects.FIRE, 5)
                .vis(ArcanaAspects.EARTH, 5)
                .vis(ArcanaAspects.WATER, 5)
                .vis(ArcanaAspects.ORDER, 3)
                .vis(ArcanaAspects.CHAOS, 3)
                .pattern("LGL")
                .pattern("L L")
                .pattern("SGS")
                .define('L', Items.LEATHER)
                .define('G', Items.INGOTS_GOLD)
                .define('S', ArcanaItems.SCANNER)
                .knowledge(Constants.resource("goggles_of_revealing"))
                .save(consumer);
    }

    @Override
    public String getName() {
        return "Arcana Magical device recipes";
    }
}
