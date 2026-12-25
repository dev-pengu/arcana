package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.common.LocalizationText;

import lombok.Getter;

import java.util.Locale;

/** The arcanum's interface text, with its English text for datagen. */
public enum ArcanumGuiText implements LocalizationText {

    /** Heads the prerequisites in a locked entry's tooltip. */
    REQUIRES("Requires:"),
    /** Stands in for a prerequisite whose entry the player can't see yet. */
    UNKNOWN_RESEARCH("Unknown research"),
    /** Shown when the player has no tabs to read. */
    NOTHING_TO_READ("Nothing to read yet"),
    /** Argument: the page type. Shown on a page no layout is registered for. */
    UNKNOWN_PAGE("Unknown page type: %s"),
    PAGE_LAYOUT_FAILED("This page couldn't be shown: %s"),
    /** The bookmark to an entry's recipe page. */
    BOOKMARK_RECIPE("Recipe"),
    /** The bookmark to an entry's summary page. */
    BOOKMARK_SUMMARY("Summary"),
    /** The arrow back to the research tabs. */
    BACK_TO_TABS("Back to research"),
    /** Argument: the recipe id. Shown on a recipe page whose recipe isn't loaded. */
    RECIPE_NOT_FOUND("Recipe not found: %s"),
    /** On an entity page whose entity isn't installed. Argument: the entity's id. */
    UNKNOWN_ENTITY("Unknown entity: %s"),
    /** On a multiblock page whose multiblock doesn't exist. Argument: the multiblock's id. */
    UNKNOWN_MULTIBLOCK("Unknown multiblock: %s"),
    /** A line of a multiblock's tooltip. Arguments: how many, and the block. */
    MULTIBLOCK_NEEDS("%s × %s"),
    /** Hovering an aspect on a recipe or multiblock page. Arguments: the aspect, how much of it. */
    ASPECT_AMOUNT("%1$s: %2$s"),
    /** Heads a locked entry's knowledge trigger in its tooltip. */
    DISCOVER("Discover:"),
    /** Stands for a knowledge trigger that doesn't describe itself. */
    DISCOVER_UNKNOWN("Something in the world, yet to be found"),
    /** Heads a locked entry's research point cost in its tooltip. */
    COSTS("Costs:"),
    /** Arguments: the aspect, its cost, how many points the player has. One line of a cost. */
    COST("%s: %s (you have %s)"),
    /** Heads what writing a research note for a research entry takes, in its tooltip. */
    NOTE_NEEDS("Research note needs:"),
    /** One of the things a research note takes. */
    NOTE_PAPER("Paper"),
    /** One of the things a research note takes. Argument: how much ink. */
    NOTE_INK("Scribing tools with %s ink"),
    /** Under what a research note takes, when the player has it all. */
    CLICK_TO_WRITE_NOTE("Click to write a research note"),
    /** On a research entry the player carries a note for. */
    HAS_NOTE("Solve your research note at a research table"),
    /** Heads the corruption forbidden knowledge brings, in its tooltip. */
    FORBIDDEN("Forbidden knowledge. Learning it brings:"),
    /** A line of what forbidden knowledge brings. Arguments: how much, the kind. */
    CORRUPTION_GAIN("+%s %s corruption"),
    /** Heads the player's corruption, in the arcanum. Argument: the total. */
    CORRUPTION_TOTAL("Corruption: %s"),
    /** A line of the player's corruption. Arguments: the kind, how much. */
    CORRUPTION_KIND("%s: %s"),
    /** Under the cost of purchase knowledge the player can buy now. */
    CLICK_TO_PURCHASE("Click to research"),
    /** Under the cost of purchase knowledge the player can't afford. */
    CANNOT_AFFORD("Not enough research points"),
    ;

    @Getter
    private final String englishText;

    ArcanumGuiText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.arcanum.gui." + name().toLowerCase(Locale.ROOT);
    }
}
