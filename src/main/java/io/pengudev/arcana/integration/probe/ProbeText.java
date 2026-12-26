package io.pengudev.arcana.integration.probe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.LocalizationText;

import lombok.Getter;

import java.util.Locale;

/** Text the mod's blocks show in probe overlays (Jade, The One Probe), with its English for datagen. */
public enum ProbeText implements LocalizationText {

    GOO_UNITS("Units: %s / %s"),
    ;

    @Getter
    private final String englishText;

    ProbeText(String englishText) {
        this.englishText = englishText;
    }

    @Override
    public String getTranslationKey() {
        return "probe." + Constants.MOD_ID + "." + name().toLowerCase(Locale.ROOT);
    }
}
