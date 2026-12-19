package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.puzzle.NotePuzzle;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.ResearchEntry;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * Writing research notes, from the arcanum. A player clicks an entry whose knowledge is research
 * knowledge they can now research, and gets a note for it, with a {@link NotePuzzle}, to solve at
 * the research table. Writing
 * one takes a sheet of paper and ink from scribing tools in their inventory, more ink the more
 * aspects the knowledge has. They can carry only one note for each knowledge at a time.
 *
 * <p>
 * The checks work on both sides, so the arcanum can say what's missing; the server makes them
 * again before writing.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResearchNotes {

    public static final int INK_PER_ASPECT = 2;

    public enum Check {

        OK,
        NOT_RESEARCH,
        ALREADY_KNOWN,
        NOT_AVAILABLE,
        HAS_NOTE,
        NO_PAPER,
        NO_INK;

        public boolean wanted() {
            return this == OK || this == NO_PAPER || this == NO_INK;
        }
    }

    public static int inkCost(Knowledge knowledge) {
        return Math.max(1, knowledge.aspects().size()) * INK_PER_ASPECT;
    }

    public static Check check(Player player, @Nullable Knowledge knowledge) {
        if (knowledge == null || knowledge.unlockMethod() != Knowledge.UnlockMethod.RESEARCH) {
            return Check.NOT_RESEARCH;
        }
        if (ArcanaAPI.get().knowledge().hasUnlocked(player, knowledge)) {
            return Check.ALREADY_KNOWN;
        }
        if (!ArcanaAPI.get().knowledge().canUnlock(player, knowledge)) {
            return Check.NOT_AVAILABLE;
        }
        if (hasNote(player, knowledge.id())) {
            return Check.HAS_NOTE;
        }
        if (!player.getAbilities().instabuild &&
                !player.getInventory().hasAnyMatching(stack -> stack.is(Items.PAPER))) {
            return Check.NO_PAPER;
        }
        if (!player.getAbilities().instabuild && inkSource(player.getInventory(), inkCost(knowledge)) == null) {
            return Check.NO_INK;
        }
        return Check.OK;
    }

    public static Check write(ServerPlayer player, @Nullable Knowledge knowledge) {
        Check check = check(player, knowledge);
        if (check != Check.OK || knowledge == null) {
            return check;
        }
        Inventory inventory = player.getInventory();
        if (!player.getAbilities().instabuild) {
            ScribingToolsItem.useInk(inventory.getItem(inkSource(inventory, inkCost(knowledge))),
                    inkCost(knowledge));
            inventory.clearOrCountMatchingItems(stack -> stack.is(Items.PAPER), 1,
                    player.inventoryMenu.getCraftSlots());
        }
        NotePuzzle puzzle = NotePuzzle.generate(knowledge, player.getRandom());
        ItemStack note = new ItemStack(puzzle != null ? ArcanaItems.RESEARCH_NOTE.get() :
                ArcanaItems.COMPLETED_RESEARCH_NOTE.get());
        ResearchNoteItem.setKnowledge(note, knowledge.id());
        if (puzzle != null) {
            ResearchNoteItem.setPuzzle(note, puzzle);
        }
        if (!inventory.add(note)) {
            player.drop(note, false);
        }
        return Check.OK;
    }

    public static boolean hasNote(Player player, ResourceLocation knowledge) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof ResearchNoteItem && knowledge.equals(ResearchNoteItem.knowledge(stack))) {
                return true;
            }
        }
        ItemStack carried = player.containerMenu.getCarried();
        return carried.getItem() instanceof ResearchNoteItem && knowledge.equals(ResearchNoteItem.knowledge(carried));
    }

    private static @Nullable Integer inkSource(Inventory inventory, int ink) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (ScribingToolsItem.ink(inventory.getItem(slot)) >= ink) {
                return slot;
            }
        }
        return null;
    }

    public static ItemStack completed(ResourceLocation knowledge) {
        ItemStack note = new ItemStack(ArcanaItems.COMPLETED_RESEARCH_NOTE.get());
        ResearchNoteItem.setKnowledge(note, knowledge);
        return note;
    }

    public static @Nullable Component entryName(ResourceLocation knowledge, boolean client) {
        for (ResearchEntry entry : ResearchData.forSide(client).entries().values()) {
            if (entry.knowledge() != null && knowledge.equals(entry.knowledge().id())) {
                return entry.researchName();
            }
        }
        return null;
    }
}
