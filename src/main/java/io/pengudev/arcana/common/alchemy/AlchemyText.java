package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.common.LocalizationText;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/** Alchemy's messages and screen labels, with their English text for datagen. */
@Getter
@RequiredArgsConstructor
public enum AlchemyText implements LocalizationText {

    /** Above the essentia pump's filter slot. */
    PUMP_FILTER("Filter"),
    /** Above the essentia pump's upgrade slots. */
    PUMP_UPGRADES("Upgrades"),
    /** On the creative jar's screen, the choice that empties it. */
    CREATIVE_JAR_EMPTY("Empty"),
    ;

    private final String englishText;

    @Override
    public String getTranslationKey() {
        return "arcana.alchemy." + name().toLowerCase(Locale.ROOT);
    }
}
