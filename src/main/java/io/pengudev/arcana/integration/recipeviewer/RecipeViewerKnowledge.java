package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.common.recipe.RecipeKnowledge;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.KnowledgeLocks;
import io.pengudev.arcana.recipe.AlchemyRecipe;
import io.pengudev.arcana.recipe.ArcaneRecipe;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps the recipe viewers' knowledge-locked recipes, such as arcane ones, in step with what the player knows.
 * Each viewer's plugin registers how to show and hide them with {@link #onKnowledgeChanged}, which runs when the
 * client's knowledge is synced or changes.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeViewerKnowledge {

    private static final List<Runnable> REFRESHERS = new CopyOnWriteArrayList<>();

    /** Whether the player on this client has all the knowledge the recipe needs. */
    public static boolean knows(ArcaneRecipe recipe) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && ArcaneCrafting.knows(player, recipe);
    }

    /** Whether the player on this client has all the knowledge the alchemy recipe needs. */
    public static boolean knows(AlchemyRecipe recipe) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && RecipeKnowledge.knowsAll(player, recipe.knowledge());
    }

    /** Whether the player on this client has learned aspect crystallization, so that the viewers list crystals. */
    public static boolean knowsCrystallization() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && KnowledgeLocks.canUse(player, ArcanaBlocks.ASPECT_CRYSTALLIZER.get());
    }

    /** Whether the viewers hide the stack from their lists: a crystal, until aspect crystallization is learned. */
    public static boolean isHidden(ItemStack stack) {
        return stack.is(ArcanaItems.ASPECT_CRYSTAL.get()) && !knowsCrystallization();
    }

    /** Returns a crystal of every aspect, as the viewers list them once aspect crystallization is learned. */
    public static List<ItemStack> crystals() {
        return ArcanaItems.ASPECT_CRYSTAL.get().creativeTabStacks();
    }

    /**
     * A research the player still needs, as a recipe it unlocks shows it.
     *
     * @param name the research entry's name
     * @param tab  the arcanum tab it's in, to help find it; none for unknown research
     */
    public record MissingResearch(Component name, @Nullable Component tab) {}

    /**
     * Returns the research the player on this client still needs for the recipe: the research entry that teaches
     * each knowledge they lack, and its tab. Research they can't see in the arcanum yet, and knowledge no entry
     * teaches, are named only as unknown research.
     */
    public static List<MissingResearch> missingResearch(ArcaneRecipe recipe) {
        return missingResearch(recipe.knowledge());
    }

    /** {@link #missingResearch(ArcaneRecipe)} for an alchemy recipe. */
    public static List<MissingResearch> missingResearch(AlchemyRecipe recipe) {
        return missingResearch(recipe.knowledge());
    }

    private static List<MissingResearch> missingResearch(List<ResourceLocation> knowledgeNeeded) {
        LocalPlayer player = Minecraft.getInstance().player;
        List<MissingResearch> missing = new ArrayList<>();
        for (ResourceLocation id : knowledgeNeeded) {
            Knowledge knowledge = ArcanaAPI.get().knowledge().get(id);
            if (player != null && knowledge != null && ArcanaAPI.get().knowledge().hasUnlocked(player, knowledge)) {
                continue;
            }
            MissingResearch research = ArcanaAPI.get().research().getEntries().stream()
                    .filter(entry -> entry.knowledge() != null && entry.knowledge().id().equals(id))
                    .filter(entry -> player != null && ArcanaAPI.get().research().isVisible(player, entry))
                    .findFirst()
                    .map(entry -> new MissingResearch(entry.researchName(),
                            Component.translatable(entry.arcanumTab().name())))
                    .orElseGet(() -> new MissingResearch(RecipeViewerText.UNKNOWN_RESEARCH.text(), null));
            if (!missing.contains(research)) {
                missing.add(research);
            }
        }
        return missing;
    }

    /** Adds what to run, on the client's main thread, when the player's knowledge or scans change. */
    public static void onKnowledgeChanged(Runnable refresher) {
        REFRESHERS.add(refresher);
    }

    /** Refreshes every viewer's recipes, after the player's knowledge changed. */
    public static void refresh() {
        for (Runnable refresher : REFRESHERS) {
            try {
                refresher.run();
            } catch (RuntimeException e) {
                ArcanaMod.log().warn("Failed to refresh a recipe viewer's recipes", e);
            }
        }
    }
}
