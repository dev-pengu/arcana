package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.recipe.FilteredLabelRecipe;
import io.pengudev.arcana.common.recipe.alchemy.CrucibleRecipeSerializer;
import io.pengudev.arcana.common.recipe.arcane.ArcaneRecipeSerializer;
import io.pengudev.arcana.common.recipe.arcane.ArcaneShapedRecipe;
import io.pengudev.arcana.common.recipe.arcane.ArcaneShapelessRecipe;
import io.pengudev.arcana.recipe.AlchemyRecipe;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import com.tterrag.registrate.util.entry.RegistryEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaRecipes {

    public static final RegistryEntry<RecipeType<ArcaneRecipe>> ARCANE_CRAFTING = REGISTRATE.simple(
            ArcaneRecipe.TYPE.getPath(), Registries.RECIPE_TYPE, () -> RecipeType.simple(ArcaneRecipe.TYPE));

    public static final RegistryEntry<ArcaneRecipeSerializer<ShapedRecipe, ArcaneShapedRecipe>> ARCANE_SHAPED = REGISTRATE
            .simple("arcane_crafting_shaped", Registries.RECIPE_SERIALIZER,
                    () -> new ArcaneRecipeSerializer<>(RecipeSerializer.SHAPED_RECIPE, ArcaneShapedRecipe::new));

    public static final RegistryEntry<ArcaneRecipeSerializer<ShapelessRecipe, ArcaneShapelessRecipe>> ARCANE_SHAPELESS = REGISTRATE
            .simple("arcane_crafting_shapeless", Registries.RECIPE_SERIALIZER,
                    () -> new ArcaneRecipeSerializer<>(RecipeSerializer.SHAPELESS_RECIPE,
                            ArcaneShapelessRecipe::new));

    public static final RegistryEntry<RecipeType<AlchemyRecipe>> ALCHEMY = REGISTRATE.simple(
            AlchemyRecipe.TYPE.getPath(), Registries.RECIPE_TYPE, () -> RecipeType.simple(AlchemyRecipe.TYPE));

    public static final RegistryEntry<CrucibleRecipeSerializer> ALCHEMY_SERIALIZER = REGISTRATE
            .simple(AlchemyRecipe.TYPE.getPath(), Registries.RECIPE_SERIALIZER, CrucibleRecipeSerializer::new);

    public static final RegistryEntry<SimpleCraftingRecipeSerializer<FilteredLabelRecipe>> FILTERED_LABEL = REGISTRATE
            .simple("filtered_jar_label", Registries.RECIPE_SERIALIZER,
                    () -> new SimpleCraftingRecipeSerializer<>(FilteredLabelRecipe::new));

    public static void init() {}
}
