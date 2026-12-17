package io.pengudev.arcana.server.research;

import io.pengudev.arcana.common.research.PlayerKnowledge;
import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.common.research.ResearchPoints;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every player's knowledge, research points and scans, saved with the world in
 * {@code data/arcana_knowledge.dat}. Keyed by player UUID, so it survives death and works for
 * players who are offline.
 */
public class KnowledgeSavedData extends SavedData {

    private static final String NAME = "arcana_knowledge";

    private final Map<UUID, PlayerKnowledge> players = new HashMap<>();
    private final Map<UUID, ResearchPoints> points = new HashMap<>();
    private final Map<UUID, PlayerScans> scans = new HashMap<>();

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
        nbt.put("players", playersTag);
        return nbt;
    }
}
