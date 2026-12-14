// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.addon;
//
// import java.util.function.Consumer;
// import net.minecraft.data.recipes.FinishedRecipe;
// import net.minecraft.resources.ResourceLocation;
//
// public interface IArcanaAddon {
//
//   /**
//    * Runs after Arcana has setup its content.
//    */
//   void intializeAddon();
//
//   /**
//    * this addons mod idi
//    * @return the Mod ID this addon uses for content
//    */
//   String addonModId();
//
//   /**
//    * Call init on custom sound class(es) here
//    */
//   default void registerSounds() {}
//
//   /**
//    * Call init on custom IWorldGenLayer class(es) here
//    */
//   default void registerWorldgenLayers() {}
//
//   default void addRecipes(Consumer<FinishedRecipe> provider) {}
//
//   default void removeRecipes(Consumer<ResourceLocation> consumer) {}
//
// }
