package io.pengudev.arcana.datagen.recipe.builder;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Builds an {@code arcana:alchemy} recipe: a catalyst, the aspects it uses up from the crucible, and the knowledge
 * needed. It's never in the vanilla recipe book.
 *
 * <pre>{@code
 * new AlchemyRecipeBuilder(ArcanaItems.THAUMIUM_INGOT.get(), 1)
 *         .catalyst(Items.IRON_INGOT)
 *         .aspect(ArcanaAspects.ORDER, 5)
 *         .knowledge(ALCHEMY)
 *         .save(consumer);
 * }</pre>
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlchemyRecipeBuilder {

    private final Item result;
    private final int count;
    private @Nullable Ingredient catalyst;
    private final Map<Aspect, Float> aspects = new LinkedHashMap<>();
    private final List<ResourceLocation> knowledge = new ArrayList<>();

    public AlchemyRecipeBuilder(ItemLike result, int count) {
        this.result = result.asItem();
        this.count = count;
    }

    /** The item that's turned into the result. */
    public AlchemyRecipeBuilder catalyst(ItemLike item) {
        return catalyst(Ingredient.of(item));
    }

    /** Any item of the tag is turned into the result. */
    public AlchemyRecipeBuilder catalyst(TagKey<Item> tag) {
        return catalyst(Ingredient.of(tag));
    }

    public AlchemyRecipeBuilder catalyst(Ingredient ingredient) {
        catalyst = ingredient;
        return this;
    }

    /** Uses up this much of the aspect from the crucible; giving an aspect again replaces its amount. */
    public AlchemyRecipeBuilder aspect(Aspect aspect, float amount) {
        if (aspect == ArcanaAspects.EMPTY || aspect == ArcanaAspects.DUMMY) {
            throw new IllegalArgumentException(aspect.id() + " is a placeholder, not a real aspect");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("An aspect amount must be more than 0, got " + amount);
        }
        aspects.put(aspect, amount);
        return this;
    }

    /** Needs this knowledge; a player must have every piece given. */
    public AlchemyRecipeBuilder knowledge(ResourceLocation id) {
        knowledge.add(id);
        return this;
    }

    /** Saves it under the result's id, in an {@code alchemy} folder. */
    public void save(Consumer<FinishedRecipe> consumer) {
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(result);
        save(consumer, item.withPrefix("alchemy/"));
    }

    public void save(Consumer<FinishedRecipe> consumer, ResourceLocation id) {
        if (catalyst == null) {
            throw new IllegalStateException("Alchemy recipe " + id + " has no catalyst");
        }
        if (aspects.isEmpty()) {
            throw new IllegalStateException("Alchemy recipe " + id + " needs at least one aspect");
        }
        consumer.accept(new Finished(id, catalyst, Collections.unmodifiableMap(new LinkedHashMap<>(aspects)), result,
                count, List.copyOf(knowledge)));
    }

    private record Finished(ResourceLocation id, Ingredient catalyst, Map<Aspect, Float> aspects, Item result,
                            int count, List<ResourceLocation> knowledge)
            implements FinishedRecipe {

        @Override
        public void serializeRecipeData(JsonObject json) {
            json.add("catalyst", catalyst.toJson());
            JsonArray entries = new JsonArray();
            aspects.forEach((aspect, amount) -> {
                JsonObject entry = new JsonObject();
                entry.addProperty("aspect", aspect.id().toString());
                entry.addProperty("amount", amount);
                entries.add(entry);
            });
            json.add("aspects", entries);
            JsonObject item = new JsonObject();
            item.addProperty("item", BuiltInRegistries.ITEM.getKey(result).toString());
            if (count > 1) {
                item.addProperty("count", count);
            }
            json.add("result", item);
            if (!knowledge.isEmpty()) {
                JsonArray ids = new JsonArray();
                knowledge.forEach(id -> ids.add(id.toString()));
                json.add("knowledge", ids);
            }
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public RecipeSerializer<?> getType() {
            return ArcanaRecipes.ALCHEMY_SERIALIZER.get();
        }

        @Override
        public @Nullable JsonObject serializeAdvancement() {
            return null;
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId() {
            return null;
        }
    }
}
