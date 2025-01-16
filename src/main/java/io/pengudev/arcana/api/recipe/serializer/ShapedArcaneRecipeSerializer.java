package io.pengudev.arcana.api.recipe.serializer;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.pengudev.arcana.api.recipe.ShapedArcaneRecipe;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

public class ShapedArcaneRecipeSerializer implements RecipeSerializer<ShapedArcaneRecipe> {

    @Override
    public ShapedArcaneRecipe fromJson(ResourceLocation p_44103_, JsonObject p_44104_) {
        return null;
    }

    @Override
    public @Nullable ShapedArcaneRecipe fromNetwork(ResourceLocation p_44105_, FriendlyByteBuf p_44106_) {
        return null;
    }

    @Override
    public void toNetwork(FriendlyByteBuf p_44101_, ShapedArcaneRecipe p_44102_) {

    }
}
