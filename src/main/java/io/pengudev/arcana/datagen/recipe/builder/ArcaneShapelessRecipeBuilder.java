package io.pengudev.arcana.datagen.recipe.builder;

import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.advancements.critereon.ImpossibleTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Builds an {@code arcana:arcane_crafting_shapeless} recipe: a shapeless recipe, as with
 * {@link ShapelessRecipeBuilder}, plus its vis and knowledge. It is never in the vanilla recipe book, so it needs
 * no {@code unlockedBy}.
 *
 * <pre>{@code
 * new ArcaneShapelessRecipeBuilder(Items.EMERALD, 2)
 *         .requires(Items.COBBLESTONE).requires(Items.DIRT)
 *         .visAll(3)
 *         .save(consumer);
 * }</pre>
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneShapelessRecipeBuilder extends ShapelessRecipeBuilder {

    private final ArcaneCost cost = new ArcaneCost();

    public ArcaneShapelessRecipeBuilder(ItemLike result, int count) {
        super(RecipeCategory.MISC, result, count);
        unlockedBy("never", new ImpossibleTrigger.TriggerInstance());
    }

    /** Costs this much of one primal, replacing {@link #visAll} for it. */
    public ArcaneShapelessRecipeBuilder vis(PrimalAspect primal, float amount) {
        cost.vis(primal, amount);
        return this;
    }

    /** Costs this much of every primal, except those given their own {@link #vis}. */
    public ArcaneShapelessRecipeBuilder visAll(float amount) {
        cost.visAll(amount);
        return this;
    }

    /** Needs this knowledge; a player must have every piece given. */
    public ArcaneShapelessRecipeBuilder knowledge(ResourceLocation id) {
        cost.knowledge(id);
        return this;
    }

    @Override
    public ArcaneShapelessRecipeBuilder requires(TagKey<Item> tag) {
        super.requires(tag);
        return this;
    }

    @Override
    public ArcaneShapelessRecipeBuilder requires(ItemLike item) {
        super.requires(item);
        return this;
    }

    @Override
    public ArcaneShapelessRecipeBuilder requires(ItemLike item, int count) {
        super.requires(item, count);
        return this;
    }

    @Override
    public ArcaneShapelessRecipeBuilder requires(Ingredient ingredient) {
        super.requires(ingredient);
        return this;
    }

    @Override
    public ArcaneShapelessRecipeBuilder requires(Ingredient ingredient, int count) {
        super.requires(ingredient, count);
        return this;
    }

    @Override
    public ArcaneShapelessRecipeBuilder group(@Nullable String group) {
        super.group(group);
        return this;
    }

    @Override
    public void save(Consumer<FinishedRecipe> consumer, ResourceLocation id) {
        super.save(recipe -> consumer.accept(cost.wrap(recipe, ArcanaRecipes.ARCANE_SHAPELESS.get())), id);
    }
}
