package io.pengudev.arcana.common.registry.commands;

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
    /** Arguments: the player, how many knowledge they newly unlocked. */
    KNOWLEDGE_UNLOCKED_ALL("%s now has every knowledge (%s new)"),
    /** Arguments: player, knowledge, the missing prerequisites. */
    KNOWLEDGE_MISSING_PREREQUISITES("%s can't unlock %s yet, missing: %s"),
    /** Arguments: player, knowledge. */
    KNOWLEDGE_TRIGGER_NOT_MET("%s can't unlock %s yet: they haven't met its trigger"),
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
    /** Argument: the id that was given. */
    POINTS_UNKNOWN_ASPECT("Unknown aspect: %s"),
    /** Arguments: the amount, the aspect, the player, their new total. */
    POINTS_ADDED("Gave %s %s research points to %s (now %s)"),
    /** Arguments: the amount, the number of aspects, the player. */
    POINTS_ADDED_ALL("Gave %s research points in each of %s aspects to %s"),
    /** Arguments: the amount taken, the aspect, the player, their new total. */
    POINTS_REMOVED("Took %s %s research points from %s (now %s)"),
    /** Arguments: the player, the aspect, the amount. */
    POINTS_SET("Set %s's %s research points to %s"),
    /** Arguments: how many aspects had points, the player. */
    POINTS_RESET("Removed research points in %s aspects from %s"),
    /** Arguments: the player, the points, e.g. "Fire 4, Order 2". */
    POINTS_LIST("%s has research points: %s"),
    /** Argument: the player. */
    POINTS_LIST_NONE("%s has no research points"),
    /** Arguments: the player, the count, the combination, the first part, the second part. */
    POINTS_COMBINED("%s combined %s %s from %s and %s"),
    /** Arguments: the first aspect, the second aspect. */
    POINTS_NO_COMBINATION("%s and %s don't combine into anything"),
    /** Arguments: the player, the first part, the second part. */
    POINTS_CANNOT_COMBINE("%s doesn't have enough %s and %s to combine"),
    /** Arguments: the player, what was scanned. */
    SCANS_SCANNED("%s scanned %s"),
    /** Arguments: the player, the target. */
    SCANS_ALREADY_SCANNED("%s has already scanned %s"),
    /** Arguments: the player, the target. */
    SCANS_NOT_SCANNABLE("%s can't scan %s"),
    /** Arguments: the player, the target. */
    SCANS_CANCELLED("Scanning %2$s for %1$s was cancelled"),
    /** Arguments: the player, the target. */
    SCANS_LACKING("%s hasn't discovered the aspects to make sense of %s"),
    /** Arguments: the player, the target. */
    SCANS_FORGOTTEN("%s forgot scanning %s"),
    /** Arguments: the player, the target. */
    SCANS_NOT_SCANNED("%s hasn't scanned %s"),
    /** Arguments: the number forgotten, the player. */
    SCANS_RESET("Forgot all %s scans of %s"),
    /** Arguments: the player, the count, the scans. */
    SCANS_LIST("%s has scanned %s things: %s"),
    /** Argument: the player. */
    SCANS_LIST_NONE("%s hasn't scanned anything"),
    /** Arguments: the player, the item. */
    CRAFTS_CRAFTED("%s crafted %s"),
    /** Arguments: the player, the item. */
    CRAFTS_ALREADY_CRAFTED("%s has already crafted %s"),
    /** Arguments: the player, the item. */
    CRAFTS_FORGOTTEN("%s forgot crafting %s"),
    /** Arguments: the player, the item. */
    CRAFTS_NOT_CRAFTED("%s hasn't crafted %s"),
    /** Arguments: the number forgotten, the player. */
    TRIGGERS_RESET("Forgot %s things %s had done toward knowledge triggers"),
    /** Arguments: the player, the trigger type, what they have done. */
    TRIGGERS_LIST("%s's %s progress: %s"),
    /** Arguments: the player, the trigger type. */
    TRIGGERS_LIST_NONE("%s has no %s progress"),
    /** Arguments: the player, the aspect. */
    ASPECTS_DISCOVERED("%s discovered %s"),
    /** Arguments: the player, the number newly discovered. */
    ASPECTS_DISCOVERED_ALL("%s discovered every aspect (%s new)"),
    /** Arguments: the player, the aspect. */
    ASPECTS_ALREADY_DISCOVERED("%s already knows %s"),
    /** Arguments: the player, the aspect. */
    ASPECTS_MISSING_PARTS("%s must discover the aspects %s is made from first"),
    /** Arguments: the player, the aspect. */
    ASPECTS_FORGOTTEN("%s forgot %s"),
    /** Arguments: the player, the aspect. */
    ASPECTS_NOT_DISCOVERED("%s hasn't discovered %s, or it is a primal, which can't be forgotten"),
    /** Arguments: the number forgotten, the player. */
    ASPECTS_RESET("Forgot %s aspects %s had discovered"),
    /** Arguments: the player, the count, the aspects. */
    ASPECTS_LIST("%s knows %s aspects: %s"),
    /** Arguments: the player, the total, permanent, common, temporary. */
    CORRUPTION_GET("%s has %s corruption: %s permanent, %s common, %s temporary"),
    /** Arguments: the player, the kind, the new amount. */
    CORRUPTION_SET("%s's %s corruption is now %s"),
    /** Arguments: what was typed. */
    CORRUPTION_UNKNOWN_KIND("Unknown corruption kind: %s"),
    /** Arguments: the kind. */
    CORRUPTION_NOT_REMOVABLE("%s corruption can't be removed; use set"),
    /** Arguments: the amount removed, the player. */
    CORRUPTION_RESET("Removed %s corruption from %s"),
    /** Argument: player. */
    VIS_NO_DEVICE("%s isn't holding a casting device"),
    /** Argument: the id that was given. */
    VIS_UNKNOWN_ASPECT("%s isn't an aspect casting devices hold"),
    /** Arguments: player, device. */
    VIS_FILLED("Filled %s's %s with vis"),
    /** Arguments: player, device. */
    VIS_EMPTIED("Emptied the vis from %s's %s"),
    /** Arguments: player, device, amount, aspect. */
    VIS_SET("%s's %s now holds %s %s"),
    /** Arguments: player, device, capacity of each primal, the vis it holds. */
    VIS_GET("%s's %s holds up to %s of each primal, and has: %s"),
    /** Arguments: player, device, capacity of each primal. */
    VIS_GET_NONE("%s's %s holds up to %s of each primal, and has none"),
    /** Argument: the id that was given. */
    NODE_UNKNOWN_TYPE("Unknown node type: %s"),
    /** Argument: the id that was given. */
    NODE_UNKNOWN_ASPECT("Unknown aspect: %s"),
    /** Argument: the position. */
    NODE_NONE("There is no aura node at %s"),
    /** Argument: the position. */
    NODE_CREATE_FAILED("Couldn't create an aura node at %s"),
    /** Argument: the position. */
    NODE_NO_ASPECTS("No aspect has any weight for a node of that type at %s, check the node_aspects files"),
    /** Arguments: the node's description, the position. */
    NODE_CREATED("Created %s at %s"),
    /** Arguments: the node's description, the position. */
    NODE_INFO("%s at %s"),
    /** Argument: the position. */
    NODE_REFILLED("Refilled the aura node at %s"),
    /** Arguments: the amount taken, the aspect, the position, the node's description after. */
    NODE_DRAINED("Drained %s %s from the aura node at %s, leaving %s"),
    /** Arguments: the amount taken, the aspect, the position. */
    NODE_DRAINED_COLLAPSED("Drained %s %s from the aura node at %s, and it collapsed"),
    /** Arguments: the node's description, the position, the distance. */
    NODE_NEAREST("Nearest aura node: %s at %s, %s blocks away"),
    /** Argument: the search radius. */
    NODE_NEAREST_NONE("No aura node in loaded chunks within %s blocks"),
    /** A node's description. Arguments: modifier, type, its aspects, e.g. "Fire 12.5/30, Order 4/20". */
    NODE_DESCRIPTION("a %s %s node with %s"),
    /** One aspect in a node's description. Arguments: aspect, vis, maximum. */
    NODE_ASPECT("%s %s/%s"),
    /** A node's aspects when it has none left. */
    NODE_ASPECTS_NONE("no aspects"),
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
