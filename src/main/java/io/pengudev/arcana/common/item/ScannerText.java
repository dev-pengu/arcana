package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.LocalizationText;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import lombok.Getter;

import java.util.Locale;

/** The scanner's messages, with their English text for datagen. */
public enum ScannerText implements LocalizationText {

    /** Shown for a scanned item with no aspects, in place of its aspect list. */
    NO_ASPECTS("No aspects"),
    /** A scan trigger's description. Argument: what to scan. */
    TRIGGER_SCAN("Scan %s"),
    /** A scan trigger's description, for a tag. Argument: something in the tag. */
    TRIGGER_SCAN_TAG("Scan %s or similar"),
    /** The title of the toast listing the research points a scan gave. */
    KNOWLEDGE_GAINED("You have gained Knowledge"),
    /** Under the crosshair, or in the tooltip, when a scan fails for lack of discovered aspects. */
    LACKING_KNOWLEDGE("Hmmm... I seem to be lacking knowledge"),
    /** The title of the toast for one newly discovered aspect. */
    ASPECT_DISCOVERED("New aspect discovered"),
    /** The title of the toast for several newly discovered aspects. */
    ASPECTS_DISCOVERED("New aspects discovered"),
    /** The toast shown when a scan meets a knowledge trigger. */
    STUDY("You feel you should go study..."),
    /** Under the crosshair, a normal-strength node's name. Argument: its type. */
    NODE_NAME("%s Node"),
    /** Under the crosshair, a node's name. Arguments: its modifier, its type. */
    NODE_NAME_MODIFIED("%s %s Node"),
    /** Under a node's aspect icon. Arguments: the vis it holds, its maximum. */
    NODE_VIS("%s/%s"),
    /** Under the crosshair, for a node with no aspects left. */
    NODE_EMPTY("Empty"),
    /** Under the crosshair, with goggles, for an essentia pipe whose essentia has nowhere to go. */
    PIPE_CLOGGED("Clogged Essentia Pipe"),
    ;

    @Getter
    private final String englishText;

    ScannerText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.scanner." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent get(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }
}
