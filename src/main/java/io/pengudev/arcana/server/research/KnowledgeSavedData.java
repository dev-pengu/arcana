package io.pengudev.arcana.server.research;

import io.pengudev.arcana.Persistable;
import io.pengudev.arcana.common.corruption.PlayerCorruption;
import io.pengudev.arcana.common.research.PlayerKnowledge;
import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.common.research.ResearchPoints;
import io.pengudev.arcana.common.research.trigger.TriggerProgress;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Every player's knowledge, research points, scans and trigger progress, saved with the world in
 * {@code data/arcana_knowledge.dat}. Keyed by player UUID, so it survives death and works for
 * players who are offline.
 */
public class KnowledgeSavedData extends SavedData {

    private static final String NAME = "arcana_knowledge";

    private final Map<UUID, PlayerKnowledge> players = new HashMap<>();
    private final Map<UUID, ResearchPoints> points = new HashMap<>();
    private final Map<UUID, PlayerScans> scans = new HashMap<>();
    private final Map<UUID, PlayerCorruption> corruption = new HashMap<>();
    /** Each player's trigger progress, by trigger type, for the types whose progress has been asked for. */
    private final Map<UUID, Map<ResourceLocation, Persistable>> triggers = new HashMap<>();
    /** Each player's saved trigger progress as loaded, kept so types not asked for, or gone, aren't lost. */
    private final Map<UUID, CompoundTag> triggerTags = new HashMap<>();

    /** Returns the server's knowledge data, which lives on the overworld. */
    public static KnowledgeSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(KnowledgeSavedData::load,
                KnowledgeSavedData::new, NAME);
    }

    /**
     * Returns a player's knowledge, creating it empty if they have none. Call {@link #setDirty()} after changing it.
     */
    public PlayerKnowledge get(UUID player) {
        return players.computeIfAbsent(player, uuid -> new PlayerKnowledge());
    }

    /**
     * Returns a player's research points, creating them empty if they have none. Call
     * {@link #setDirty()} after changing them.
     */
    public ResearchPoints points(UUID player) {
        return points.computeIfAbsent(player, uuid -> new ResearchPoints());
    }

    /**
     * Returns what a player has scanned, creating it empty if they have scanned nothing. Call
     * {@link #setDirty()} after changing it.
     */
    public PlayerScans scans(UUID player) {
        return scans.computeIfAbsent(player, uuid -> new PlayerScans());
    }

    /**
     * Returns a player's corruption, creating it empty if they have none. Call {@link #setDirty()}
     * after changing it.
     */
    public PlayerCorruption corruption(UUID player) {
        return corruption.computeIfAbsent(player, uuid -> new PlayerCorruption());
    }

    /**
     * Returns a player's progress for a trigger type, loading it or creating it empty; null if the
     * type saves none. Call {@link #setDirty()} after changing it.
     */
    @SuppressWarnings("unchecked")
    public <S extends Persistable> @Nullable S triggers(UUID player, TriggerProgress<S> progress) {
        Map<ResourceLocation, Persistable> states = triggers.computeIfAbsent(player, uuid -> new HashMap<>());
        Persistable state = states.get(progress.type());
        if (state == null) {
            S created = progress.newState();
            if (created == null) {
                return null;
            }
            CompoundTag saved = triggerTags.getOrDefault(player, new CompoundTag());
            created.load(saved.getCompound(progress.type().toString()));
            states.put(progress.type(), created);
            state = created;
        }
        return (S) state;
    }

    private static KnowledgeSavedData load(CompoundTag nbt) {
        KnowledgeSavedData data = new KnowledgeSavedData();
        CompoundTag playersTag = nbt.getCompound("players");
        for (String key : playersTag.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                CompoundTag tag = playersTag.getCompound(key);
                PlayerKnowledge knowledge = new PlayerKnowledge();
                knowledge.load(tag);
                data.players.put(uuid, knowledge);
                ResearchPoints researchPoints = new ResearchPoints();
                researchPoints.load(tag);
                data.points.put(uuid, researchPoints);
                PlayerScans playerScans = new PlayerScans();
                playerScans.load(tag);
                data.scans.put(uuid, playerScans);
                PlayerCorruption playerCorruption = new PlayerCorruption();
                playerCorruption.load(tag);
                data.corruption.put(uuid, playerCorruption);
                if (tag.contains("triggers")) {
                    data.triggerTags.put(uuid, tag.getCompound("triggers"));
                }
            } catch (IllegalArgumentException e) {
                // not a UUID: skip it
            }
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(CompoundTag nbt) {
        CompoundTag playersTag = new CompoundTag();
        players.forEach((uuid, knowledge) -> {
            if (!knowledge.ids().isEmpty()) {
                CompoundTag tag = new CompoundTag();
                knowledge.save(tag);
                playersTag.put(uuid.toString(), tag);
            }
        });
        points.forEach((uuid, researchPoints) -> {
            if (!researchPoints.isEmpty()) {
                CompoundTag tag = playersTag.getCompound(uuid.toString());
                researchPoints.save(tag);
                playersTag.put(uuid.toString(), tag);
            }
        });
        scans.forEach((uuid, playerScans) -> {
            if (!playerScans.isEmpty()) {
                CompoundTag tag = playersTag.getCompound(uuid.toString());
                playerScans.save(tag);
                playersTag.put(uuid.toString(), tag);
            }
        });
        corruption.forEach((uuid, playerCorruption) -> {
            if (!playerCorruption.isEmpty()) {
                CompoundTag tag = playersTag.getCompound(uuid.toString());
                playerCorruption.save(tag);
                playersTag.put(uuid.toString(), tag);
            }
        });
        Set<UUID> withTriggers = new HashSet<>(triggerTags.keySet());
        withTriggers.addAll(triggers.keySet());
        for (UUID uuid : withTriggers) {
            CompoundTag triggersTag = triggerTags.getOrDefault(uuid, new CompoundTag()).copy();
            triggers.getOrDefault(uuid, Map.of()).forEach((type, state) -> {
                CompoundTag stateTag = new CompoundTag();
                state.save(stateTag);
                if (stateTag.isEmpty()) {
                    triggersTag.remove(type.toString());
                } else {
                    triggersTag.put(type.toString(), stateTag);
                }
            });
            if (!triggersTag.isEmpty()) {
                CompoundTag tag = playersTag.getCompound(uuid.toString());
                tag.put("triggers", triggersTag);
                playersTag.put(uuid.toString(), tag);
            }
        }
        nbt.put("players", playersTag);
        return nbt;
    }
}
