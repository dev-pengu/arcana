package io.pengudev.arcana.common.recipe.alchemy;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.registry.ArcanaAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** Reads and sends {@code arcana:alchemy} recipes. The format is on {@link io.pengudev.arcana.recipe.AlchemyRecipe}. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CrucibleRecipeSerializer implements RecipeSerializer<CrucibleRecipe> {

    @Override
    public CrucibleRecipe fromJson(ResourceLocation id, JsonObject json) {
        Ingredient catalyst = Ingredient.fromJson(GsonHelper.getNonNull(json, "catalyst"), false);
        ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true);
        return new CrucibleRecipe(id, catalyst, aspects(id, json), result, knowledge(json));
    }

    private static AspectList aspects(ResourceLocation id, JsonObject json) {
        AspectList aspects = AspectList.CODEC.parse(JsonOps.INSTANCE, GsonHelper.getNonNull(json, "aspects"))
                .getOrThrow(false, error -> {
                    throw new JsonSyntaxException("Invalid aspects in alchemy recipe " + id + ": " + error);
                });
        if (aspects.isEmpty()) {
            throw new JsonParseException("Alchemy recipe " + id + " needs at least one aspect");
        }
        for (AspectStack stack : aspects) {
            Aspect aspect = stack.getAspect();
            if (aspect == ArcanaAspects.EMPTY || aspect == ArcanaAspects.DUMMY) {
                throw new JsonParseException("Alchemy recipe " + id + " uses " + aspect.id() +
                        ", which is a placeholder, not a real aspect");
            }
            if (stack.getAmount() <= 0) {
                throw new JsonParseException("Alchemy recipe " + id + " uses " + stack.getAmount() + " " +
                        aspect.id() + "; amounts must be more than 0");
            }
        }
        return aspects;
    }

    private static List<ResourceLocation> knowledge(JsonObject json) {
        List<ResourceLocation> knowledge = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "knowledge", new JsonArray())) {
            knowledge.add(Constants.parseResource(GsonHelper.convertToString(element, "knowledge")));
        }
        return knowledge;
    }

    @Override
    public CrucibleRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        Ingredient catalyst = Ingredient.fromNetwork(buffer);
        AspectList aspects = AspectList.read(buffer);
        ItemStack result = buffer.readItem();
        List<ResourceLocation> knowledge = buffer.readList(FriendlyByteBuf::readResourceLocation);
        return new CrucibleRecipe(id, catalyst, aspects, result, knowledge);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, CrucibleRecipe recipe) {
        recipe.catalyst().toNetwork(buffer);
        recipe.aspects().write(buffer);
        buffer.writeItem(recipe.result());
        buffer.writeCollection(recipe.knowledge(), FriendlyByteBuf::writeResourceLocation);
    }
}
