package io.pengudev.arcana.datagen.recipe.builder;

import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.advancements.critereon.ImpossibleTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Builds an {@code arcana:arcane_crafting_shaped} recipe: a shaped recipe, as with {@link ShapedRecipeBuilder},
 * plus its vis and knowledge. It is never in the vanilla recipe book, so it needs no {@code unlockedBy}.
 *
 * <pre>{@code
 * new ArcaneShapedRecipeBuilder(ArcanaItems.GOGGLES.get(), 1)
 *         .pattern("lll").pattern("lcl").pattern("pgp")
 *         .define('l', Items.LEATHER)
 *         .vis(ArcanaAspects.ORDER, 10)
 *         .knowledge(GOGGLES_KNOWLEDGE)
 *         .save(consumer);
 * }</pre>
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneShapedRecipeBuilder extends ShapedRecipeBuilder {

    private final ArcaneCost cost = new ArcaneCost();

    public ArcaneShapedRecipeBuilder(ItemLike result, int count) {
        super(RecipeCategory.MISC, result, count);
        unlockedBy("never", new ImpossibleTrigger.TriggerInstance());
    }

    /** Costs this much of one primal, replacing {@link #visAll} for it. */
    public ArcaneShapedRecipeBuilder vis(PrimalAspect primal, float amount) {
        cost.vis(primal, amount);
        return this;
    }

    /** Costs this much of every primal, except those given their own {@link #vis}. */
    public ArcaneShapedRecipeBuilder visAll(float amount) {
        cost.visAll(amount);
        return this;
    }

    /** Needs this knowledge; a player must have every piece given. */
    public ArcaneShapedRecipeBuilder knowledge(ResourceLocation id) {
        cost.knowledge(id);
        return this;
    }

    @Override
    public ArcaneShapedRecipeBuilder pattern(String row) {
        super.pattern(row);
        return this;
    }

    @Override
    public ArcaneShapedRecipeBuilder define(Character symbol, TagKey<Item> tag) {
        super.define(symbol, tag);
        return this;
    }

    @Override
    public ArcaneShapedRecipeBuilder define(Character symbol, ItemLike item) {
        super.define(symbol, item);
        return this;
    }

    @Override
    public ArcaneShapedRecipeBuilder define(Character symbol, Ingredient ingredient) {
        super.define(symbol, ingredient);
        return this;
    }

    @Override
    public ArcaneShapedRecipeBuilder group(@Nullable String group) {
        super.group(group);
        return this;
    }

    @Override
    public ArcaneShapedRecipeBuilder showNotification(boolean show) {
        super.showNotification(show);
        return this;
    }

    @Override
    public void save(Consumer<FinishedRecipe> consumer, ResourceLocation id) {
        super.save(recipe -> consumer.accept(cost.wrap(recipe, ArcanaRecipes.ARCANE_SHAPED.get())), id);
    }
}
