package io.pengudev.arcana.server.research;

import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket.Action;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket.Delta;
import io.pengudev.arcana.common.network.packet.SyncKnowledgePacket;
import io.pengudev.arcana.common.research.PlayerKnowledge;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.event.KnowledgeEvent;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Changes and reads players' knowledge on the server. Every change is saved with the world, sent to
 * the player, and posted as a {@link KnowledgeEvent}.
 *
 * <p>
 * Players get all their knowledge when they log in, and after that only what changed, as a
 * {@link KnowledgeDeltaPacket} with a checksum of the full set. A client whose set stops matching
 * asks for everything again; see {@link #handleSyncRequest}.
 *
 * <p>
 * Knowledge passed in is looked up again by id in the currently loaded data, so its
 * prerequisites are always the current ones, even if the caller kept an instance from before a
 * {@code /reload}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class KnowledgeManager {

    private static final int SYNC_REQUEST_COOLDOWN_TICKS = 20;

    /** Whether {@link #unlockAutomatic} is running, so the unlocks it makes don't start it again. */
    private static boolean unlockingAutomatic;

    /** The server tick of each online player's last sync request. */
    private static final Map<UUID, Integer> lastSyncRequest = new HashMap<>();

    /** Returns the ids of the knowledge the player has unlocked, as a read-only view. */
    public static Set<ResourceLocation> unlockedIds(ServerPlayer player) {
        return knowledgeOf(player).ids();
    }

    public static UnlockResult unlock(ServerPlayer player, Knowledge knowledge) {
        Knowledge loaded = loaded(knowledge);
        if (loaded == null) {
            return UnlockResult.NOT_LOADED;
        }
        PlayerKnowledge unlocked = knowledgeOf(player);
        if (unlocked.has(loaded.id())) {
            return UnlockResult.ALREADY_UNLOCKED;
        }
        for (Knowledge prerequisite : loaded.preRequisite()) {
            if (!unlocked.has(prerequisite.id())) {
                return UnlockResult.MISSING_PREREQUISITES;
            }
        }
        if (!isTriggerMet(player, loaded)) {
            return UnlockResult.TRIGGER_NOT_MET;
        }
        if (MinecraftForge.EVENT_BUS.post(new KnowledgeEvent.Unlock(player, loaded))) {
            return UnlockResult.CANCELLED;
        }
        unlocked.add(loaded.id());
        changed(player, List.of(loaded), List.of());
        MinecraftForge.EVENT_BUS.post(new KnowledgeEvent.Unlocked(player, loaded));
        unlockAutomatic(player);
        return UnlockResult.UNLOCKED;
    }

    public static boolean isTriggerMet(ServerPlayer player, Knowledge knowledge) {
        return knowledge.trigger() == null || knowledge.trigger().isMet(player);
    }

    public static List<Knowledge> unlockAutomatic(ServerPlayer player) {
        if (unlockingAutomatic) {
            return List.of();
        }
        unlockingAutomatic = true;
        try {
            List<Knowledge> unlockedNow = new ArrayList<>();
            boolean changed = true;
            while (changed) {
                changed = false;
                for (Knowledge knowledge : ResearchData.server().knowledge().values()) {
                    if (knowledge.unlockMethod() == Knowledge.UnlockMethod.AUTOMATIC &&
                            !knowledgeOf(player).has(knowledge.id()) &&
                            unlock(player, knowledge) == UnlockResult.UNLOCKED) {
                        unlockedNow.add(knowledge);
                        changed = true;
                    }
                }
            }
            return unlockedNow;
        } finally {
            unlockingAutomatic = false;
        }
    }

    public static UnlockResult purchase(ServerPlayer player, Knowledge knowledge) {
        Knowledge loaded = loaded(knowledge);
        if (loaded == null) {
            return UnlockResult.NOT_LOADED;
        }
        if (knowledgeOf(player).has(loaded.id())) {
            return UnlockResult.ALREADY_UNLOCKED;
        }
        if (loaded.unlockMethod() != Knowledge.UnlockMethod.PURCHASE) {
            return UnlockResult.NOT_PURCHASABLE;
        }
        if (!isTriggerMet(player, loaded)) {
            return UnlockResult.TRIGGER_NOT_MET;
        }
        if (!ResearchPointsManager.canAfford(ResearchPointsManager.points(player), loaded.aspects())) {
            return UnlockResult.CANNOT_AFFORD;
        }
        UnlockResult result = unlock(player, loaded);
        if (result == UnlockResult.UNLOCKED) {
            ResearchPointsManager.spend(player, loaded.aspects());
        }
        return result;
    }

    public static List<Knowledge> forceUnlock(ServerPlayer player, Knowledge knowledge) {
        Knowledge loaded = loaded(knowledge);
        if (loaded == null) {
            return List.of();
        }
        PlayerKnowledge unlocked = knowledgeOf(player);
        List<Knowledge> added = new ArrayList<>();
        addWithPrerequisites(loaded, unlocked, added);
        if (!added.isEmpty()) {
            changed(player, added, List.of());
            added.forEach(k -> MinecraftForge.EVENT_BUS.post(new KnowledgeEvent.Unlocked(player, k)));
            unlockAutomatic(player);
        }
        return added;
    }

    /**
     * Unlocks every loaded knowledge the player lacks, as {@link #forceUnlock} would each, sending them one change.
     *
     * @return the knowledge newly unlocked
     */
    public static List<Knowledge> forceUnlockAll(ServerPlayer player) {
        PlayerKnowledge unlocked = knowledgeOf(player);
        List<Knowledge> added = new ArrayList<>();
        for (Knowledge knowledge : ResearchData.server().knowledge().values()) {
            addWithPrerequisites(knowledge, unlocked, added);
        }
        if (!added.isEmpty()) {
            changed(player, added, List.of());
            added.forEach(k -> MinecraftForge.EVENT_BUS.post(new KnowledgeEvent.Unlocked(player, k)));
            unlockAutomatic(player);
        }
        return added;
    }

    /** Unlocks the knowledge's missing prerequisites depth first, then the knowledge itself. */
    private static void addWithPrerequisites(
                                             Knowledge knowledge, PlayerKnowledge unlocked, List<Knowledge> added) {
        if (unlocked.has(knowledge.id())) {
            return;
        }
        for (Knowledge prerequisite : knowledge.preRequisite()) {
            addWithPrerequisites(prerequisite, unlocked, added);
        }
        unlocked.add(knowledge.id());
        added.add(knowledge);
    }

    public static List<Knowledge> revoke(ServerPlayer player, Knowledge knowledge) {
        PlayerKnowledge unlocked = knowledgeOf(player);
        if (!unlocked.has(knowledge.id())) {
            return List.of();
        }
        Knowledge loaded = loaded(knowledge);
        Set<Knowledge> revoked = new LinkedHashSet<>();
        revoked.add(loaded != null ? loaded : knowledge);

        boolean found = true;
        while (found) {
            found = false;
            for (Knowledge candidate : ResearchData.server().knowledge().values()) {
                if (!revoked.contains(candidate) && unlocked.has(candidate.id()) &&
                        candidate.preRequisite().stream().anyMatch(revoked::contains)) {
                    revoked.add(candidate);
                    found = true;
                }
            }
        }

        revoked.forEach(k -> unlocked.remove(k.id()));
        changed(player, List.of(), List.copyOf(revoked));
        revoked.forEach(k -> MinecraftForge.EVENT_BUS.post(new KnowledgeEvent.Revoked(player, k)));
        return List.copyOf(revoked);
    }

    public static int revokeAll(ServerPlayer player) {
        int removed = knowledgeOf(player).clear();
        if (removed > 0) {
            KnowledgeSavedData.get(player.server).setDirty();
            sync(player);
        }
        return removed;
    }

    /** Sends the player all their unlocked knowledge, replacing what their client had. */
    public static void sync(ServerPlayer player) {
        if (canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new SyncKnowledgePacket(Set.copyOf(unlockedIds(player))));
        }
    }

    /**
     * Answers a client asking for a full sync because its knowledge no longer matches the server's.
     * Ignored if the same player asked less than {@link #SYNC_REQUEST_COOLDOWN_TICKS} ago.
     */
    public static void handleSyncRequest(ServerPlayer player) {
        int now = player.server.getTickCount();
        Integer last = lastSyncRequest.get(player.getUUID());
        if (last != null && now - last < SYNC_REQUEST_COOLDOWN_TICKS) {
            return;
        }
        lastSyncRequest.put(player.getUUID(), now);
        sync(player);
    }

    /** Forgets what is kept about a player while they are online. Call when they log out. */
    public static void playerLoggedOut(ServerPlayer player) {
        lastSyncRequest.remove(player.getUUID());
    }

    /**
     * Returns whether packets can be sent to the player. Players without a real connection, such as
     * other mods' fake players, can't be sent to: Forge fails trying.
     */
    public static boolean canReceivePackets(ServerPlayer player) {
        return !(player instanceof FakePlayer) && player.connection != null &&
                player.connection.connection.channel() != null;
    }

    private static PlayerKnowledge knowledgeOf(ServerPlayer player) {
        return KnowledgeSavedData.get(player.server).get(player.getUUID());
    }

    /** Saves a change and sends it to the player as a delta. */
    private static void changed(ServerPlayer player, List<Knowledge> added, List<Knowledge> removed) {
        KnowledgeSavedData.get(player.server).setDirty();
        if (canReceivePackets(player)) {
            List<Delta> changeEvents = new ArrayList<>();
            added.stream()
                    .map(Knowledge::id)
                    .forEach(id -> changeEvents.add(new Delta(id, Action.ADDED)));
            removed.stream()
                    .map(Knowledge::id)
                    .forEach(id -> changeEvents.add(new Delta(id, Action.REMOVED)));
            NetworkService.sendToPlayer(
                    player, new KnowledgeDeltaPacket(changeEvents, knowledgeOf(player).checksum()));
        }
    }

    private static @Nullable Knowledge loaded(Knowledge knowledge) {
        return ResearchData.server().knowledge().get(knowledge.id());
    }
}
