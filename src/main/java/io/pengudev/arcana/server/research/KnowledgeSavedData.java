package io.pengudev.arcana.server.research;

import io.pengudev.arcana.common.research.PlayerKnowledge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every player's knowledge, saved with the world in {@code data/arcana_knowledge.dat}. Keyed by
 * player UUID, so it survives death and works for players who are offline.
 */
public class KnowledgeSavedData extends SavedData {

    private static final String NAME = "arcana_knowledge";

    private final Map<UUID, PlayerKnowledge> players = new HashMap<>();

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

    private static KnowledgeSavedData load(CompoundTag nbt) {
        KnowledgeSavedData data = new KnowledgeSavedData();
        CompoundTag playersTag = nbt.getCompound("players");
        for (String key : playersTag.getAllKeys()) {
            try {
                PlayerKnowledge knowledge = new PlayerKnowledge();
                knowledge.load(playersTag.getCompound(key));
                data.players.put(UUID.fromString(key), knowledge);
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
        nbt.put("players", playersTag);
        return nbt;
    }
}
