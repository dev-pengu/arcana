package io.pengudev.arcana.api.recipe;

import lombok.Getter;
import net.minecraft.world.item.ItemStack;

@Getter
public class InfusionRecipe {

    private ItemStack recipeInput;
    private Object recipeOutput;
}
