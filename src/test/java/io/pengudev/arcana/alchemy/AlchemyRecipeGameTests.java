package io.pengudev.arcana.alchemy;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.recipe.alchemy.Alchemy;
import io.pengudev.arcana.common.recipe.alchemy.CrucibleRecipe;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.datagen.recipe.ArcanaRecipeProvider;
import io.pengudev.arcana.recipe.AlchemyRecipe;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Alchemy recipes: reading, sending, generating, and finding them for a catalyst, the crucible's aspects and a player.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlchemyRecipeGameTests {

    private static final ResourceLocation KNOWLEDGE = new ResourceLocation("arcana_test", "arcane_recipe");
    private static final ResourceLocation GOLD = new ResourceLocation("arcana_test", "alchemy_gold");

    private static final AspectList ENOUGH = AspectList.of(new AspectStack(ArcanaAspects.ORDER, 5),
            new AspectStack(ArcanaAspects.CRYSTAL, 3), new AspectStack(ArcanaAspects.FIRE, 10));

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static ServerPlayer player(GameTestHelper helper, boolean knowsRecipe) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        if (knowsRecipe) {
            Knowledge knowledge = Objects.requireNonNull(ArcanaAPI.get().knowledge().get(KNOWLEDGE));
            ArcanaAPI.get().knowledge().forceUnlock(player, knowledge);
        }
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void recipesReadTheirCatalystAspectsResultAndKnowledge(GameTestHelper helper) {
        AlchemyRecipe recipe = (AlchemyRecipe) helper.getLevel().getRecipeManager().byKey(GOLD).orElseThrow();
        checkEquals(helper, ArcanaRecipes.ALCHEMY.get(), recipe.getType(), "type");
        check(helper, recipe.catalyst().test(new ItemStack(Items.IRON_INGOT)), "iron is the catalyst");
        check(helper, !recipe.catalyst().test(new ItemStack(Items.COPPER_INGOT)), "copper isn't");
        checkEquals(helper, 5F, recipe.aspects().get(ArcanaAspects.ORDER), "order");
        checkEquals(helper, 2F, recipe.aspects().get(ArcanaAspects.CRYSTAL), "crystal, not only primals");
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        check(helper, result.is(Items.GOLD_INGOT) && result.getCount() == 2, "makes two gold");
        checkEquals(helper, List.of(KNOWLEDGE), recipe.knowledge(), "knowledge");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void recipesAreSentToClients(GameTestHelper helper) {
        CrucibleRecipe recipe = (CrucibleRecipe) helper.getLevel().getRecipeManager().byKey(GOLD).orElseThrow();
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        ArcanaRecipes.ALCHEMY_SERIALIZER.get().toNetwork(buffer, recipe);
        CrucibleRecipe sent = ArcanaRecipes.ALCHEMY_SERIALIZER.get().fromNetwork(GOLD, buffer);
        check(helper, sent.catalyst().test(new ItemStack(Items.IRON_INGOT)), "catalyst sent");
        checkEquals(helper, recipe.aspects(), sent.aspects(), "aspects sent");
        check(helper, ItemStack.matches(recipe.result(), sent.result()), "result sent");
        checkEquals(helper, recipe.knowledge(), sent.knowledge(), "knowledge sent");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itNeedsTheCatalystEnoughAspectsAndTheKnowledge(GameTestHelper helper) {
        ServerPlayer knows = player(helper, true);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        AlchemyRecipe found = Alchemy.find(helper.getLevel(), iron, ENOUGH, knows);
        checkEquals(helper, GOLD, found == null ? null : found.getId(), "iron with enough aspects");
        check(helper, Alchemy.find(helper.getLevel(), new ItemStack(Items.COPPER_INGOT), ENOUGH, knows) == null,
                "nothing for the wrong catalyst");
        AspectList short1 = AspectList.of(new AspectStack(ArcanaAspects.ORDER, 4.5F),
                new AspectStack(ArcanaAspects.CRYSTAL, 2));
        check(helper, Alchemy.find(helper.getLevel(), iron, short1, knows) == null, "nothing short of order");
        AspectList missing = AspectList.of(new AspectStack(ArcanaAspects.ORDER, 20));
        check(helper, Alchemy.find(helper.getLevel(), iron, missing, knows) == null, "nothing without crystal");
        check(helper, Alchemy.find(helper.getLevel(), iron, ENOUGH, player(helper, false)) == null,
                "nothing without the knowledge");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aRecipeWithNoKnowledgeIsForEveryoneAndTakesTags(GameTestHelper helper) {
        AlchemyRecipe found = Alchemy.find(helper.getLevel(), new ItemStack(Items.BIRCH_PLANKS),
                AspectList.of(new AspectStack(ArcanaAspects.EARTH, 1)), player(helper, false));
        checkEquals(helper, new ResourceLocation("arcana_test", "alchemy_free_stick"),
                found == null ? null : found.getId(), "any planks");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void badRecipesAreRefused(GameTestHelper helper) {
        String base = """
                {"type": "arcana:alchemy", "catalyst": {"item": "minecraft:iron_ingot"},
                 "result": {"item": "minecraft:gold_ingot"}%s}
                """;
        List<String> bad = List.of("",
                ", \"aspects\": []",
                ", \"aspects\": [{\"aspect\": \"arcana:empty\", \"amount\": 1}]",
                ", \"aspects\": [{\"aspect\": \"arcana:order\", \"amount\": 0}]",
                ", \"aspects\": [{\"aspect\": \"arcana:not_an_aspect\", \"amount\": 1}]");
        for (String aspects : bad) {
            try {
                ArcanaRecipes.ALCHEMY_SERIALIZER.get().fromJson(GOLD,
                        GsonHelper.parse(base.formatted(aspects)));
                helper.fail("accepted a recipe with aspects: " + aspects);
                return;
            } catch (JsonParseException | IllegalStateException expected) {
                // refused, as it should be
            }
        }
        helper.succeed();
    }

    /** Builds alchemy recipes with the datagen helpers. */
    private static class Provider extends ArcanaRecipeProvider {

        private final Consumer<Consumer<FinishedRecipe>> recipes;

        Provider(Consumer<Consumer<FinishedRecipe>> recipes) {
            super(new PackOutput(Path.of(".")));
            this.recipes = recipes;
        }

        @Override
        protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
            recipes.accept(consumer);
        }

        @Override
        public String getName() {
            return "Alchemy recipe test";
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theDatagenHelperWritesRecipesTheSerializerReads(GameTestHelper helper) {
        List<FinishedRecipe> built = new ArrayList<>();
        new AlchemyHelpers().gold(built::add);
        checkEquals(helper, 2, built.size(), "recipes");

        FinishedRecipe gold = built.get(0);
        checkEquals(helper, new ResourceLocation("minecraft", "alchemy/gold_ingot"), gold.getId(),
                "named after the result");
        check(helper, gold.serializeAdvancement() == null, "no recipe book advancement");
        JsonObject json = gold.serializeRecipe();
        checkEquals(helper, "arcana:alchemy", json.get("type").getAsString(), "type");
        CrucibleRecipe read = ArcanaRecipes.ALCHEMY_SERIALIZER.get().fromJson(gold.getId(), json);
        check(helper, read.catalyst().test(new ItemStack(Items.IRON_INGOT)), "catalyst");
        checkEquals(helper, 5F, read.aspects().get(ArcanaAspects.ORDER), "order");
        checkEquals(helper, 1.5F, read.aspects().get(ArcanaAspects.LIGHT), "light");
        checkEquals(helper, 3, read.result().getCount(), "three gold");
        checkEquals(helper, List.of(KNOWLEDGE), read.knowledge(), "knowledge");

        CrucibleRecipe stick = ArcanaRecipes.ALCHEMY_SERIALIZER.get().fromJson(built.get(1).getId(),
                built.get(1).serializeRecipe());
        check(helper, stick.catalyst().test(new ItemStack(Items.OAK_PLANKS)), "tag catalyst");
        checkEquals(helper, List.of(), stick.knowledge(), "no knowledge");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theDatagenHelperNeedsACatalystAndAnAspect(GameTestHelper helper) {
        List<Runnable> bad = List.of(
                () -> new AlchemyHelpers().noCatalyst(),
                () -> new AlchemyHelpers().noAspects(),
                () -> new AlchemyHelpers().placeholderAspect());
        for (Runnable build : bad) {
            try {
                build.run();
                helper.fail("built a bad recipe");
                return;
            } catch (IllegalArgumentException | IllegalStateException expected) {
                // refused, as it should be
            }
        }
        helper.succeed();
    }

    /** Reaches the provider's protected helpers. */
    private static class AlchemyHelpers extends Provider {

        AlchemyHelpers() {
            super(consumer -> {});
        }

        void gold(Consumer<FinishedRecipe> consumer) {
            alchemy(Items.GOLD_INGOT, 3)
                    .catalyst(Items.IRON_INGOT)
                    .aspect(ArcanaAspects.ORDER, 5)
                    .aspect(ArcanaAspects.LIGHT, 1.5F)
                    .knowledge(KNOWLEDGE)
                    .save(consumer);
            alchemy(Items.STICK)
                    .catalyst(ItemTags.PLANKS)
                    .aspect(ArcanaAspects.EARTH, 1)
                    .save(consumer, new ResourceLocation("arcana_test", "datagen_stick"));
        }

        void noCatalyst() {
            alchemy(Items.STICK).aspect(ArcanaAspects.EARTH, 1).save(recipe -> {});
        }

        void noAspects() {
            alchemy(Items.STICK).catalyst(Items.DIRT).save(recipe -> {});
        }

        void placeholderAspect() {
            alchemy(Items.STICK).catalyst(Items.DIRT).aspect(ArcanaAspects.EMPTY, 1);
        }
    }
}
