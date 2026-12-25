package io.pengudev.arcana.datagen.recipe.builder;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
final class ArcaneCost {

    private final Map<Aspect, Float> vis = new LinkedHashMap<>();
    private float visAll;
    private final List<ResourceLocation> knowledge = new ArrayList<>();

    void vis(PrimalAspect primal, float amount) {
        if (!ArcaneCrafting.PRIMALS.get().contains(primal)) {
            throw new IllegalArgumentException(primal.id() + " isn't one of the six primals");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("A vis cost must be more than 0, got " + amount);
        }
        vis.put(primal, amount);
    }

    void visAll(float amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("vis_all can't be less than 0, got " + amount);
        }
        visAll = amount;
    }

    void knowledge(ResourceLocation id) {
        knowledge.add(id);
    }

    FinishedRecipe wrap(FinishedRecipe recipe, RecipeSerializer<?> serializer) {
        return new Finished(recipe, serializer, Map.copyOf(vis), visAll, List.copyOf(knowledge));
    }

    private record Finished(FinishedRecipe recipe, RecipeSerializer<?> serializer, Map<Aspect, Float> vis,
                            float visAll, List<ResourceLocation> knowledge)
            implements FinishedRecipe {

        @Override
        public void serializeRecipeData(JsonObject json) {
            recipe.serializeRecipeData(json);
            if (visAll > 0) {
                json.addProperty("vis_all", visAll);
            }
            if (!vis.isEmpty()) {
                JsonArray entries = new JsonArray();
                ArcaneCrafting.PRIMALS.get().stream().filter(vis::containsKey).forEach(primal -> {
                    JsonObject entry = new JsonObject();
                    entry.addProperty("aspect", primal.id().toString());
                    entry.addProperty("amount", vis.get(primal));
                    entries.add(entry);
                });
                json.add("vis", entries);
            }
            if (!knowledge.isEmpty()) {
                JsonArray ids = new JsonArray();
                knowledge.forEach(id -> ids.add(id.toString()));
                json.add("knowledge", ids);
            }
        }

        @Override
        public ResourceLocation getId() {
            return recipe.getId();
        }

        @Override
        public RecipeSerializer<?> getType() {
            return serializer;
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
