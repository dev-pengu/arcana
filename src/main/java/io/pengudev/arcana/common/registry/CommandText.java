package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.LocalizationText;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import lombok.Getter;

import java.util.Locale;

/** The messages of Arcana's commands, with their English text for datagen. */
public enum CommandText implements LocalizationText {

    /** Argument: id. */
    KNOWLEDGE_UNKNOWN("Unknown knowledge: %s"),
    /** Arguments: knowledge, player, how many were newly unlocked. */
    KNOWLEDGE_FORCE_UNLOCKED("Unlocked %s for %s (%s newly unlocked, including prerequisites)"),
    /** Arguments: knowledge, player. */
    KNOWLEDGE_UNLOCKED("Unlocked %s for %s"),
    /** Arguments: player, knowledge. */
    KNOWLEDGE_ALREADY_UNLOCKED("%s already has %s"),
    /** Arguments: player, knowledge, the missing prerequisites. */
    KNOWLEDGE_MISSING_PREREQUISITES("%s can't unlock %s yet, missing: %s"),
    /** Arguments: knowledge, player. */
    KNOWLEDGE_UNLOCK_CANCELLED("Unlocking %s for %s was cancelled"),
    /** Arguments: knowledge, player, how many were revoked in total. */
    KNOWLEDGE_REVOKED("Revoked %s from %s (%s in total, including knowledge that depends on it)"),
    /** Arguments: player, knowledge. */
    KNOWLEDGE_NOT_UNLOCKED("%s doesn't have %s"),
    /** Arguments: how many were removed, player. */
    KNOWLEDGE_RESET("Removed all %s knowledge from %s"),
    /** Arguments: player, count, list. */
    KNOWLEDGE_LIST("%s has %s knowledge: %s"),
    /** Argument: player. */
    KNOWLEDGE_LIST_NONE("%s has no knowledge"),
    ;

    @Getter
    private final String englishText;

    CommandText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.command." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent get(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }
}
