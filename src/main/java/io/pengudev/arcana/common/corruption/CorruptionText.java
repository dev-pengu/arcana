package io.pengudev.arcana.common.corruption;

import io.pengudev.arcana.common.LocalizationText;
import io.pengudev.arcana.corruption.CorruptionType;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import lombok.Getter;

import java.util.Locale;

/** Names of the kinds of corruption, with their English text for datagen. */
public enum CorruptionText implements LocalizationText {

    PERMANENT("Permanent"),
    COMMON("Common"),
    TEMPORARY("Temporary"),
    ;

    @Getter
    private final String englishText;

    CorruptionText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.corruption." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent get(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }

    /** The name of a kind of corruption. */
    public static MutableComponent name(CorruptionType type) {
        return valueOf(type.name()).get();
    }
}
