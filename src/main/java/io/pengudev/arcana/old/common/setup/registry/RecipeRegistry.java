// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.setup.registry;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.recipe.ArcanaRecipeType;
// import io.pengudev.arcana.api.recipe.ShapedArcaneRecipe;
// import io.pengudev.arcana.api.recipe.serializer.ShapedArcaneRecipeSerializer;
// import net.minecraft.world.item.crafting.RecipeSerializer;
// import net.minecraft.world.item.crafting.RecipeType;
// import net.minecraftforge.registries.DeferredRegister;
// import net.minecraftforge.registries.ForgeRegistries;
// import net.minecraftforge.registries.RegistryObject;
//
// public class RecipeRegistry {
//     public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.Keys.RECIPE_SERIALIZERS, ArcanaMod.MODID);
//     public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.Keys.RECIPE_TYPES, ArcanaMod.MODID);
//
//     public static String SHAPED_ARCANE_CRAFTING_ID = "shaped_arcane_crafting";
//
//     public static final RegistryObject<RecipeType<ShapedArcaneRecipe>> SHAPED_ARCANE_RECIPE_TYPE = RECIPE_TYPES.register(SHAPED_ARCANE_CRAFTING_ID, ArcanaRecipeType::new);
//     public static final RegistryObject<ShapedArcaneRecipeSerializer> SHAPED_ARCANE_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(SHAPED_ARCANE_CRAFTING_ID, ShapedArcaneRecipeSerializer::new);
// }
