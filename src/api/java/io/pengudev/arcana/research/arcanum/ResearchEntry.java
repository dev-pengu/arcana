package io.pengudev.arcana.research.arcanum;

import io.pengudev.arcana.research.Knowledge;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An entry in the arcanum. Loaded from the {@code arcana/research_entries} folder of datapacks. Two
 * instances with the same {@link #id()} are equal.
 *
 * <p>
 * Whether a player can see an entry, and whether it is unlocked, depends on its knowledge, its
 * parents and its {@link #hidden()}, {@link #showWhenAnyParentUnlocked()} and {@link #isSecret()}
 * flags. {@link io.pengudev.arcana.module.ResearchAPI} describes the rules.
 *
 * @see io.pengudev.arcana.module.ResearchAPI
 */
public interface ResearchEntry {

    /** Returns this entry's id: the id of the file it was loaded from. */
    ResourceLocation id();

    /**
     * Returns the knowledge a player needs to unlock this entry, or {@code null} if it is unlocked as
     * soon as its tab is.
     */
    @Nullable
    Knowledge knowledge();

    /** Returns the tab this entry is on. */
    Tab arcanumTab();

    /**
     * Returns the entries that lead to this one. They may be on other tabs. An entry is only
     * available once its parents are unlocked; see {@link #showWhenAnyParentUnlocked()}.
     *
     * @return the parents, or an empty list if it has none
     */
    List<ResearchEntry> parents();

    /** Returns the entry's pages, in the order they are shown. May be empty. */
    List<EntryPage> pages();

    /** Returns where the entry is drawn on its tab. */
    CoordinatePair coordinates();

    /** Returns the item drawn for the entry. A copy, so changing it doesn't change the entry. */
    ItemStack icon();

    /** Returns the entry's name. */
    Component researchName();

    /** Returns a short description of the entry, shown with its name. */
    Component researchText();

    /**
     * Returns whether the entry stays out of sight until it is available, i.e. until its parents are
     * unlocked. Unlike {@link #isSecret()}, it appears before it is unlocked.
     */
    boolean hidden();

    /**
     * Returns whether the entry becomes available when any one of its parents is unlocked, instead of
     * needing all of them.
     */
    boolean showWhenAnyParentUnlocked();

    /**
     * Returns whether the entry stays out of sight until it is unlocked, even when it is available.
     * Takes precedence over {@link #hidden()}.
     */
    boolean isSecret();

    /** Writes this entry in its datapack file format, without its id. */
    JsonObject serialize();

    /**
     * A position on a tab.
     *
     * @param x the horizontal position; higher is further right
     * @param y the vertical position; higher is further down
     */
    record CoordinatePair(int x, int y) {}
}
