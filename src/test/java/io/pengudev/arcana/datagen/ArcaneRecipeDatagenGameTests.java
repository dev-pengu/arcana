package io.pengudev.arcana.datagen;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.recipe.arcane.ArcaneShapedRecipe;
import io.pengudev.arcana.common.recipe.arcane.ArcaneShapelessRecipe;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.datagen.recipe.ArcanaRecipeProvider;

import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonObject;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** The arcane recipe helpers of {@link ArcanaRecipeProvider} write recipes the arcane serializers read. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcaneRecipeDatagenGameTests {

    private static final ResourceLocation KNOWLEDGE = new ResourceLocation("arcana_test", "arcane_recipe");

    /** Builds one shaped and one shapeless arcane recipe. */
    private static class Provider extends ArcanaRecipeProvider {

        Provider() {
            super(new PackOutput(Path.of(".")));
        }

        @Override
        protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
            arcaneShaped(Items.DIAMOND)
                    .pattern("DD").pattern("DD")
                    .define('D', Items.DIRT)
                    .vis(ArcanaAspects.FIRE, 5)
                    .vis(ArcanaAspects.ORDER, 2)
                    .knowledge(KNOWLEDGE)
                    .save(consumer, new ResourceLocation("arcana_test", "datagen_shaped"));
            arcaneShapeless(Items.EMERALD, 2)
                    .visAll(3)
                    .requires(Items.COBBLESTONE)
                    .vis(ArcanaAspects.WATER, 10)
                    .requires(Items.DIRT)
                    .save(consumer, new ResourceLocation("arcana_test", "datagen_shapeless"));
        }

        @Override
        public String getName() {
            return "Arcane recipe test";
        }

        List<FinishedRecipe> build() {
            List<FinishedRecipe> recipes = new ArrayList<>();
            buildRecipes(recipes::add);
            return recipes;
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void helpersWriteRecipesTheSerializersRead(GameTestHelper helper) {
        List<FinishedRecipe> recipes = new Provider().build();
        checkEquals(helper, 2, recipes.size(), "recipes");

        FinishedRecipe shaped = recipes.get(0);
        checkEquals(helper, ArcanaRecipes.ARCANE_SHAPED.get(), shaped.getType(), "shaped type");
        check(helper, shaped.serializeAdvancement() == null, "no recipe book advancement");
        JsonObject shapedJson = shaped.serializeRecipe();
        checkEquals(helper, "arcana:arcane_crafting_shaped", shapedJson.get("type").getAsString(), "shaped id");
        ArcaneShapedRecipe readShaped = ArcanaRecipes.ARCANE_SHAPED.get().fromJson(shaped.getId(), shapedJson);
        checkEquals(helper, 5F, readShaped.visCost().get(ArcanaAspects.FIRE), "fire");
        checkEquals(helper, 2F, readShaped.visCost().get(ArcanaAspects.ORDER), "order");
        checkEquals(helper, List.of(KNOWLEDGE), readShaped.knowledge(), "knowledge");
        checkEquals(helper, 4, readShaped.getIngredients().size(), "four dirt");

        FinishedRecipe shapeless = recipes.get(1);
        check(helper, shapeless.serializeAdvancement() == null, "no recipe book advancement");
        ArcaneShapelessRecipe readShapeless = ArcanaRecipes.ARCANE_SHAPELESS.get()
                .fromJson(shapeless.getId(), shapeless.serializeRecipe());
        checkEquals(helper, 6, readShapeless.visCost().size(), "every primal");
        checkEquals(helper, 10F, readShapeless.visCost().get(ArcanaAspects.WATER), "water replaced");
        checkEquals(helper, 3F, readShapeless.visCost().get(ArcanaAspects.EARTH), "earth");
        checkEquals(helper, List.of(), readShapeless.knowledge(), "no knowledge");
        checkEquals(helper, 2, readShapeless.getResultItem(helper.getLevel().registryAccess()).getCount(),
                "two emeralds");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyPrimalsCanBeCosts(GameTestHelper helper) {
        try {
            new Provider() {

                @Override
                protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
                    arcaneShaped(Items.DIAMOND).vis(ArcanaAspects.EMPTY, 1);
                }
            }.build();
            helper.fail("the empty placeholder aspect isn't a cost");
        } catch (IllegalArgumentException expected) {
            helper.succeed();
        }
    }
}
