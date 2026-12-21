package io.pengudev.arcana.datagen.recipe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class WoodRecipesProvider extends ArcanaRecipeProvider {

  private static List<WoodTypeEntry> DEFAULT_ENTRIES;

  private static List<WoodTypeEntry> getDefaultEntries() {
    if (DEFAULT_ENTRIES == null) {
      final String modId = Constants.MOD_ID;
      return DEFAULT_ENTRIES =
          Arrays.asList(
              woodType(modId, "greatwood")
                  .planks(ArcanaBlocks.GREATWOOD_PLANK.asItem())
                  .log(ArcanaBlocks.GREATWOOD_LOG.asItem())
                  .strippedLog(ArcanaBlocks.STRIPPED_GREATWOOD_LOG.asItem())
                  .wood(ArcanaBlocks.GREATWOOD_WOOD.asItem())
                  .strippedWood(ArcanaBlocks.STRIPPED_GREATWOOD_WOOD.asItem())
                  .door(ArcanaBlocks.GREATWOOD_DOOR.asItem())
                  .trapdoor(ArcanaBlocks.GREATWOOD_TRAPDOOR.asItem())
                  .sign(ArcanaBlocks.GREATWOOD_SIGN.asItem())
                  .build());
    }
    return DEFAULT_ENTRIES;
  }

  private static WoodTypeEntry.WoodTypeEntryBuilder woodType(String modId, String woodName) {
    return WoodTypeEntry.builder().modId(modId).woodName(woodName);
  }

  public WoodRecipesProvider(PackOutput packOutput) {
    super(packOutput);
  }

  @Override
  protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
    for (WoodTypeEntry wood : getDefaultEntries()) {
      if (wood.getWood() != null && wood.getLog() != null) {
        shaped(wood.getWood(), 3, wood.getLog())
            .pattern("LL")
            .pattern("LL")
            .define('L', wood.getLog())
            .save(consumer);
      }
      if (wood.getStrippedWood() != null && wood.getStrippedLog() != null) {
        shaped(wood.getStrippedWood(), 3, wood.getStrippedLog())
            .pattern("LL")
            .pattern("LL")
            .define('L', wood.getStrippedLog())
            .save(consumer);
      }
      shapeless(wood.getPlanks(), 4, wood.getLogTag()).requires(wood.getLogTag()).save(consumer);
      if (wood.getStairs() != null) {
        shaped(wood.getStairs(), 4, wood.getPlanks())
            .pattern("P  ")
            .pattern("PP ")
            .pattern("PPP")
            .define('P', wood.getPlanks())
            .save(consumer);
      }
      if (wood.getSlab() != null) {
        shaped(wood.getSlab(), 6, wood.getPlanks())
            .pattern("PPP")
            .define('P', wood.getPlanks())
            .save(consumer);
      }
      if (wood.getFence() != null) {
        shaped(wood.getFence(), 3, wood.getPlanks())
            .pattern("PSP")
            .pattern("PSP")
            .define('P', wood.getPlanks())
            .define('S', wood.getStickTag())
            .save(consumer);
      }
      if (wood.getFenceGate() != null) {
        shaped(wood.getFenceGate(), wood.getPlanks())
            .pattern("SPS")
            .pattern("SPS")
            .define('P', wood.getPlanks())
            .define('S', wood.getStickTag())
            .save(consumer);
      }
      if (wood.getDoor() != null) {
        shaped(wood.getDoor(), 3, wood.getPlanks())
            .pattern("PP")
            .pattern("PP")
            .pattern("PP")
            .define('P', wood.getPlanks())
            .save(consumer);
      }
      if (wood.getTrapdoor() != null) {
        shaped(wood.getTrapdoor(), 2, wood.getPlanks())
            .pattern("PPP")
            .pattern("PPP")
            .define('P', wood.getPlanks())
            .save(consumer);
      }
      if (wood.getPressurePlate() != null) {
        shaped(wood.getPressurePlate(), wood.getPlanks())
            .pattern("PP")
            .define('P', wood.getPlanks())
            .save(consumer);
      }
      if (wood.getButton() != null) {
        shapeless(wood.getButton(), wood.getPlanks()).requires(wood.getPlanks()).save(consumer);
      }
      if (wood.getStick() != null) {
        shaped(wood.getStick(), 2, wood.getPlanks())
            .pattern("P")
            .pattern("P")
            .define('P', wood.getPlanks())
            .save(consumer);
      }
      if (wood.getSign() != null) {
        shaped(wood.getSign(), 3, wood.getPlanks())
            .pattern("PPP")
            .pattern("PPP")
            .pattern(" S ")
            .define('P', wood.getPlanks())
            .define('S', wood.getStickTag())
            .save(consumer);
      }
      if (wood.getHangingSign() != null && wood.getStrippedLog() != null) {
        shaped(wood.getHangingSign(), 6, wood.getStrippedLog())
            .pattern("C C")
            .pattern("LLL")
            .pattern("LLL")
            .define('C', Items.CHAIN)
            .define('L', wood.getStrippedLog())
            .save(consumer);
      }
      if (wood.getBoat() != null) {
        shaped(wood.getBoat(), wood.getPlanks())
            .pattern("P P")
            .pattern("PPP")
            .define('P', wood.getPlanks())
            .save(consumer);

        if (wood.getChestBoat() != null) {
          shapeless(wood.getChestBoat(), wood.getBoat())
              .requires(wood.getBoat())
              .requires(Tags.Items.CHESTS_WOODEN)
              .save(consumer);
        }
      }
    }
  }

  @Override
  public String getName() {
    return "Arcana wood recipes";
  }
}
