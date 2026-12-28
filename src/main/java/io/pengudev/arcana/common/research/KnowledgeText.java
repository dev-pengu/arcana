package io.pengudev.arcana.common.research;

import io.pengudev.arcana.common.LocalizationText;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/** Messages about a player's knowledge, with their English text for datagen. */
@Getter
@RequiredArgsConstructor
public enum KnowledgeText implements LocalizationText {

    /** Over the hotbar, when a player uses a block or item they lack the knowledge for. Argument: its name. */
    MISSING("You lack the knowledge to understand the %s"),
    ;

    private final String englishText;

    @Override
    public String getTranslationKey() {
        return "arcana.knowledge." + name().toLowerCase(Locale.ROOT);
    }
}
