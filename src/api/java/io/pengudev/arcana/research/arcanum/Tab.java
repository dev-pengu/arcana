package io.pengudev.arcana.research.arcanum;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/**
 * A tab of the arcanum, holding research entries. Loaded from the {@code arcana/research_tabs}
 * folder of datapacks. Two instances with the same {@link #id()} are equal.
 *
 * <p>
 * A tab is locked until the player has its {@linkplain #unlockKnowledge() unlock knowledge}, if it
 * has any. Every entry on a locked tab is locked too.
 *
 * @see io.pengudev.arcana.module.ResearchAPI
 */
public interface Tab {

    /** The background of a tab whose file doesn't name one. */
    ResourceLocation DEFAULT_BACKGROUND = ResourceLocation.fromNamespaceAndPath(ArcanaAPI.MOD_ID,
            "textures/research/research_bg1_b.png");

    /** Returns this tab's id: the id of the file it was loaded from. */
    ResourceLocation id();

    /** Returns the translation key of the tab's name, e.g. {@code "arcana.arcanum.tab.basics"}. */
    String name();

    /** Returns the item drawn on the tab. A copy, so changing it doesn't change the tab. */
    ItemStack icon();

    /**
     * Returns where the tab goes among the others: lower comes first, and tabs with the same value
     * are ordered by id.
     */
    int sort();

    /**
     * Returns the texture drawn behind the tab's entries, e.g.
     * {@code arcana:textures/research/basics_bg.png}: {@link #DEFAULT_BACKGROUND} if the tab's file
     * doesn't name one.
     */
    ResourceLocation background();

    /**
     * Returns the knowledge a player needs to open this tab, or {@code null} if the tab is always
     * open.
     */
    @Nullable
    Knowledge unlockKnowledge();

    /** Writes this tab in its datapack file format, without its id. */
    JsonObject serialize();
}
