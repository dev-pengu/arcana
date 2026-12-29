package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.common.LocalizationText;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/** Alchemy's messages and screen labels, with their English text for datagen. */
@Getter
@RequiredArgsConstructor
public enum AlchemyText implements LocalizationText {

    /** Above the essentia pump's aspect crystal slot. */
    PUMP_ASPECT("Aspect"),
    /** Above the essentia pump's enchanted filter slot. */
    PUMP_FILTER("Filter"),
    /** Under the essentia pump's slots. Argument: units drawn per second lately, e.g. 2.5. */
    PUMP_FLOW("Flow: %s essentia/s"),
    /** Under {@link #PUMP_FLOW}. Argument: the most units per second the pump can draw with its filter. */
    PUMP_MAX_FLOW("Max: %s essentia/s"),
    /** On an enchanted filter. Argument: a + per level, or a - per level below 0. */
    FILTER_EFFICIENCY("%sEfficiency"),
    /** On an enchanted filter. Argument: a + per level, or a - per level below 0. */
    FILTER_SPEED("%sSpeed"),
    /** Above the athanor's slot for items to digest. */
    ATHANOR_INPUT("Input"),
    /** Above the athanor's fuel gauge. */
    ATHANOR_FUEL("Fuel"),
    /** Above the athanor's enchanted filter slot. */
    ATHANOR_FILTER("Filter"),
    /** The athanor's venting button while it vents essentia with nowhere to go. */
    ATHANOR_VENTING_ON("Venting: On"),
    /** The athanor's venting button while it keeps essentia with nowhere to go. */
    ATHANOR_VENTING_OFF("Venting: Off"),
    /** The tooltip on the athanor's venting button. */
    ATHANOR_VENTING_TOOLTIP("Vent essentia that has nowhere to go into the air as flux, above the top alembic"),
    /** Above the athanor's water tank. */
    ATHANOR_WATER("Water"),
    /** Above the athanor's essentia pool. */
    ATHANOR_ESSENTIA("Essentia"),
    /** Above the athanor's jar slot. */
    ATHANOR_JAR("Jar"),
    /** A line on the athanor's pool. Arguments: the aspect, units of it. */
    ATHANOR_POOL_ASPECT("%s: %s"),
    /** On the athanor's jar slot. Argument: how many more units the pool holds with a jar. */
    ATHANOR_JAR_TOOLTIP("An empty jar holds %s more essentia; a void jar also voids what an item gives over that"),
    /** On the athanor's water tank. Arguments: millibuckets it holds, how many it holds at most. */
    ATHANOR_WATER_AMOUNT("%s / %s mB"),
    /** On an alembic's tank or an athanor's pool. Arguments: units it holds, how many it holds at most. */
    TANK_AMOUNT("%s / %s"),
    /** On an empty tank. */
    TANK_EMPTY("Empty"),
    /** On a locked alembic's tank. Argument: the aspect it's locked to. */
    ALEMBIC_LOCKED("Locked to %s"),
    /** On a locked alembic's tank, under {@link #ALEMBIC_LOCKED}. */
    ALEMBIC_CLICK_TO_UNLOCK("Click to unlock"),
    /** On an unlocked alembic's tank that holds essentia. Argument: its aspect. */
    ALEMBIC_CLICK_TO_LOCK("Click to lock to %s"),
    /** On an empty, unlocked alembic's tank. */
    ALEMBIC_DRAG_TO_LOCK("Drag an aspect here from a recipe viewer to lock it"),
    /** In the goggles, under an aspect crystallizer's contents. Argument: the percent its catalyst has turned. */
    CRYSTALLIZER_PROGRESS("Crystallizing: %s%%"),
    /** In the goggles, under an aspect crystallizer's contents. Argument: the essentia one crystal uses. */
    CRYSTALLIZER_WAITING("Waiting for %s essentia"),
    /** On the creative jar's screen, the choice that empties it. */
    CREATIVE_JAR_EMPTY("Empty"),
    /** A filled phial's tooltip. Arguments: the units it holds, and its capacity. */
    PHIAL_AMOUNT("%s/%s essentia"),
    /** Over the hotbar, when a filtered label is put on a jar that already holds essentia. */
    FILTERED_LABEL_NEEDS_EMPTY_JAR("A filtered label only goes on an empty jar"),
    ;

    private final String englishText;

    @Override
    public String getTranslationKey() {
        return "arcana.alchemy." + name().toLowerCase(Locale.ROOT);
    }
}
