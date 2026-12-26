package io.pengudev.arcana.common.recipe.alchemy;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.recipe.AlchemyRecipe;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** An {@code arcana:alchemy} recipe, as read from a datapack. See {@link AlchemyRecipe}. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CrucibleRecipe implements AlchemyRecipe {

    private final ResourceLocation id;
    private final Ingredient catalyst;
    private final AspectList aspects;
    private final ItemStack result;
    private final List<ResourceLocation> knowledge;

    public CrucibleRecipe(ResourceLocation id, Ingredient catalyst, AspectList aspects, ItemStack result,
                          List<ResourceLocation> knowledge) {
        this.id = id;
        this.catalyst = catalyst;
        this.aspects = aspects;
        this.result = result;
        this.knowledge = List.copyOf(knowledge);
    }

    @Override
    public Ingredient catalyst() {
        return catalyst;
    }

    @Override
    public AspectList aspects() {
        return aspects;
    }

    @Override
    public List<ResourceLocation> knowledge() {
        return knowledge;
    }

    /** The item made, the same as {@link #getResultItem}, which doesn't need the registries. */
    public ItemStack result() {
        return result;
    }

    /** Whether the container's first slot holds the catalyst. */
    @Override
    public boolean matches(Container container, Level level) {
        return container.getContainerSize() > 0 && catalyst.test(container.getItem(0));
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, catalyst);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ArcanaBlocks.CRUCIBLE.get());
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ArcanaRecipes.ALCHEMY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ArcanaRecipes.ALCHEMY.get();
    }
}
