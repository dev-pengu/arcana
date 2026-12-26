package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.LocalizationText;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import lombok.Getter;

import java.util.Locale;

/** Text for the arcanum, research table, research notes and scribing tools, with English text for datagen. */
public enum ScribingText implements LocalizationText {

    /** The arcanum's tooltip: how to get one. */
    ARCANUM_HOW_TO_GET("Right-click a bookshelf with a wand to make one"),
    /** Scribing tools' tooltip. Arguments: ink left, ink when full. */
    INK("Ink: %s/%s"),
    /** Argument: the research's name. Shown after using a completed note. */
    NOTE_LEARNED("You have learned %s"),
    /** Argument: the research's name. */
    NOTE_ALREADY_KNOWN("You already know %s"),
    /** Argument: the research's name. */
    NOTE_NOT_READY("You don't yet understand enough to learn %s"),
    /** Argument: the research's name. */
    NOTE_CANNOT_LEARN("%s can't be learned"),
    /** On a completed note's tooltip. */
    NOTE_USE_HINT("Use to learn it"),
    /** A research note's tooltip. Argument: the knowledge it researches. */
    NOTE_FOR("Research: %s"),
    /** In the research table's work area when it holds no note. */
    /** Shown when scribing tools are used on a table with no other table beside it. */
    TABLE_NEEDS_PAIR("A research table needs two tables side by side"),
    TABLE_NO_NOTE("Place a research note on the table"),
    /** In the research table's work area when its note is solved. */
    TABLE_COMPLETE("Research complete!"),
    /** Under {@link #TABLE_COMPLETE}. */
    TABLE_COMPLETE_HINT("Use the note to learn it"),
    /** Over the puzzle when the table has no ink. */
    TABLE_NO_INK("The table needs scribing tools with ink"),
    /** A hint in the research table's search field. */
    TABLE_SEARCH("Search aspects"),
    /** An aspect's tooltip at the research table. Argument: the player's points of it. */
    ASPECT_POINTS("Research points: %s"),
    /** A combination aspect's tooltip at the research table. Arguments: its two parts. */
    ASPECT_PARTS("Made from %s and %s"),
    /** An aspect's tooltip in the research table's list. */
    ASPECT_DRAG("Drag onto an aspect to combine them (shift for ten), or onto a cell to place it"),
    /** Argument: the combination. Shown while dragging an aspect over another. */
    ASPECT_MAKES("Makes %s"),
    /** The name shown for an aspect the player hasn't discovered. */
    ASPECT_UNKNOWN("Unknown aspect"),
    /** A fixed aspect's tooltip on a research note. */
    CELL_FIXED("Part of the research: link it to the others"),
    /** A blocked cell's tooltip on a research note. */
    CELL_BLOCKED("Blocked: link around it"),
    /** A placed aspect's tooltip on a research note. */
    CELL_REMOVE("Right-click to remove it"),
    /** Under an undiscovered aspect of the research. */
    CELL_UNKNOWN("Not yet discovered: combine aspects to find it"),
    ;

    @Getter
    private final String englishText;

    ScribingText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.scribing." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent get(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }
}
