package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.common.LocalizationText;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import lombok.Getter;

import java.util.Locale;

/** Descriptions of knowledge triggers, shown in the arcanum, with their English text for datagen. */
public enum TriggerText implements LocalizationText {

    /** An advancement trigger's description. Argument: the advancement's title. */
    ADVANCEMENT("Earn the advancement %s"),
    /** A craft trigger's description. Argument: the item. */
    CRAFT("Craft %s"),
    /** A craft trigger's description, for a tag. Argument: an item in the tag. */
    CRAFT_TAG("Craft %s or similar"),
    /** Joins two parts of a trigger that must both be met. */
    AND("%s and %s"),
    /** Joins two parts of a trigger of which either will do. */
    OR("%s or %s"),
    ;

    @Getter
    private final String englishText;

    TriggerText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.trigger." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent get(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }
}
