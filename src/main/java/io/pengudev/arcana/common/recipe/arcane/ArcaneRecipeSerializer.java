package io.pengudev.arcana.common.recipe.arcane;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.conditions.ICondition;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneRecipeSerializer<R extends CraftingRecipe, T extends WrappedArcaneRecipe<R>>
                                   implements RecipeSerializer<T> {

    @FunctionalInterface
    public interface Factory<R, T> {

        T create(R crafting, AspectList visCost, List<ResourceLocation> knowledge);
    }

    private final RecipeSerializer<R> base;
    private final Factory<R, T> factory;

    public ArcaneRecipeSerializer(RecipeSerializer<R> base, Factory<R, T> factory) {
        this.base = base;
        this.factory = factory;
    }

    @Override
    public T fromJson(ResourceLocation id, JsonObject json) {
        return factory.create(base.fromJson(id, json), vis(id, json), knowledge(json));
    }

    @Override
    public T fromJson(ResourceLocation id, JsonObject json, ICondition.IContext context) {
        return factory.create(base.fromJson(id, json, context), vis(id, json), knowledge(json));
    }

    private static AspectList vis(ResourceLocation id, JsonObject json) {
        Map<Aspect, Float> cost = new LinkedHashMap<>();
        if (json.has("vis_all")) {
            float all = GsonHelper.getAsFloat(json, "vis_all");
            if (all < 0) {
                throw new JsonParseException("Arcane recipe " + id + " has a vis_all of " + all +
                        "; it can't be less than 0");
            }
            if (all > 0) {
                ArcaneCrafting.PRIMALS.get().forEach(primal -> cost.put(primal, all));
            }
        }
        if (json.has("vis")) {
            AspectList vis = AspectList.CODEC.parse(JsonOps.INSTANCE, json.get("vis"))
                    .getOrThrow(false, error -> {
                        throw new JsonSyntaxException("Invalid vis in arcane recipe " + id + ": " + error);
                    });
            for (AspectStack stack : vis) {
                Aspect aspect = stack.getAspect();
                if (!ArcaneCrafting.PRIMALS.get().contains(aspect)) {
                    throw new JsonParseException("Arcane recipe " + id + " costs " + aspect.id() +
                            ", which isn't one of the six primals");
                }
                if (stack.getAmount() <= 0) {
                    throw new JsonParseException("Arcane recipe " + id + " costs " + stack.getAmount() + " " +
                            aspect.id() + "; costs must be more than 0");
                }
                cost.put(aspect, stack.getAmount());
            }
        }
        List<AspectStack> stacks = new ArrayList<>();
        cost.forEach((aspect, amount) -> stacks.add(new AspectStack(aspect, amount)));
        return AspectList.of(stacks);
    }

    private static List<ResourceLocation> knowledge(JsonObject json) {
        List<ResourceLocation> knowledge = new ArrayList<>();
        JsonArray array = GsonHelper.getAsJsonArray(json, "knowledge", new JsonArray());
        for (JsonElement element : array) {
            knowledge.add(Constants.parseResource(GsonHelper.convertToString(element, "knowledge")));
        }
        return knowledge;
    }

    @Override
    public @Nullable T fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        R crafting = base.fromNetwork(id, buffer);
        AspectList vis = AspectList.read(buffer);
        List<ResourceLocation> knowledge = buffer.readList(FriendlyByteBuf::readResourceLocation);
        return crafting == null ? null : factory.create(crafting, vis, knowledge);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, T recipe) {
        base.toNetwork(buffer, recipe.crafting());
        recipe.visCost().write(buffer);
        buffer.writeCollection(recipe.knowledge(), FriendlyByteBuf::writeResourceLocation);
    }
}
