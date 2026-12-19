package io.pengudev.arcana.module;

import io.pengudev.arcana.research.arcanum.ResearchEntry;
import io.pengudev.arcana.research.arcanum.Tab;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * API module for looking up the arcanum's tabs and research entries, and for working out what a
 * player can see in it. Get it from {@code ArcanaAPI.get().research()}.
 *
 * <p>
 * Tabs and entries come from the {@code arcana/research_tabs} and {@code arcana/research_entries}
 * folders of datapacks. The server sends them to clients, so lookups work on both sides, each giving
 * that side's copy. Whether a player has something unlocked comes from their knowledge (see
 * {@link KnowledgeAPI}), so the player methods work on both sides the same way the knowledge ones do.
 *
 * <p>
 * For a player, an entry is:
 * <ul>
 * <li><b>unlocked</b> if its tab is unlocked and it needs no knowledge or they have that knowledge;
 * <li><b>available</b> if its tab is unlocked and all its parents are unlocked, or any of them if
 * {@link ResearchEntry#showWhenAnyParentUnlocked()} is set. An entry without parents is always
 * available;
 * <li><b>visible</b> if it is unlocked, or if it isn't {@linkplain ResearchEntry#isSecret() secret}
 * and is either available or not {@linkplain ResearchEntry#hidden() hidden}. So a hidden entry
 * appears once it can be researched, and a secret one only once it has been.
 * </ul>
 */
public interface ResearchAPI {

    // -----------------------------------------------------------------
    // Loaded tabs and entries
    // -----------------------------------------------------------------

    /** Looks up a tab by its id, or returns {@code null} if none is loaded with that id. */
    @Nullable
    Tab getTab(ResourceLocation id);

    /** Returns every tab, ordered by {@link Tab#sort()} and then by id. */
    List<Tab> getTabs();

    /** Looks up an entry by its id, or returns {@code null} if none is loaded with that id. */
    @Nullable
    ResearchEntry getEntry(ResourceLocation id);

    /** Returns every entry, ordered by id. */
    List<ResearchEntry> getEntries();

    /** Returns the entries on a tab, ordered by id. */
    List<ResearchEntry> getEntries(Tab tab);

    // -----------------------------------------------------------------
    // Player state
    // -----------------------------------------------------------------

    /** Returns whether the player can open the tab: it needs no knowledge, or they have it. */
    boolean isTabUnlocked(Player player, Tab tab);

    /** Returns whether the entry is unlocked for the player; see the class description. */
    boolean isUnlocked(Player player, ResearchEntry entry);

    /** Returns whether the entry is available to the player; see the class description. */
    boolean isAvailable(Player player, ResearchEntry entry);

    /** Returns whether the entry is visible to the player; see the class description. */
    boolean isVisible(Player player, ResearchEntry entry);

    /** Returns the entries on a tab that are visible to the player, or none if the tab is locked. */
    List<ResearchEntry> getVisibleEntries(Player player, Tab tab);
}
