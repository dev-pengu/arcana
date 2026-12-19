package io.pengudev.arcana.common.research;

import io.pengudev.arcana.client.research.ClientKnowledge;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeTrigger;
import io.pengudev.arcana.server.research.KnowledgeManager;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Implementation of the knowledge API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class KnowledgeApiImpl implements KnowledgeAPI {

    public static final KnowledgeApiImpl INSTANCE = new KnowledgeApiImpl();

    @Override
    public @Nullable Knowledge get(ResourceLocation id) {
        return ResearchData.current().knowledge().get(id);
    }

    @Override
    public Collection<Knowledge> getAll() {
        return ResearchData.current().knowledge().values();
    }

    /**
     * Returns the ids the player has unlocked: the saved ones on the server, the synced ones for the
     * local player on a client, and none for anyone else.
     */
    static Set<ResourceLocation> unlockedIds(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return KnowledgeManager.unlockedIds(serverPlayer);
        }
        if (player.level().isClientSide && player.isLocalPlayer()) {
            return ClientKnowledge.unlocked();
        }
        return Set.of();
    }

    /** Returns the player's side's loaded copy of the knowledge, or {@code null} if it isn't loaded there. */
    private static @Nullable Knowledge loaded(Player player, Knowledge knowledge) {
        return ResearchData.forSide(player.level().isClientSide).knowledge().get(knowledge.id());
    }

    @Override
    public boolean hasUnlocked(Player player, Knowledge knowledge) {
        return unlockedIds(player).contains(knowledge.id());
    }

    @Override
    public Set<Knowledge> getUnlocked(Player player) {
        Set<ResourceLocation> ids = unlockedIds(player);
        Set<Knowledge> unlocked = new LinkedHashSet<>();
        for (Knowledge knowledge : ResearchData.forSide(player.level().isClientSide).knowledge().values()) {
            if (ids.contains(knowledge.id())) {
                unlocked.add(knowledge);
            }
        }
        return unlocked;
    }

    @Override
    public List<Knowledge> getMissingPrerequisites(Player player, Knowledge knowledge) {
        Knowledge loaded = loaded(player, knowledge);
        Set<ResourceLocation> ids = unlockedIds(player);
        List<Knowledge> missing = new ArrayList<>();
        for (Knowledge prerequisite : (loaded != null ? loaded : knowledge).preRequisite()) {
            if (!ids.contains(prerequisite.id())) {
                missing.add(prerequisite);
            }
        }
        return missing;
    }

    @Override
    public boolean isTriggerMet(Player player, Knowledge knowledge) {
        Knowledge loaded = loaded(player, knowledge);
        KnowledgeTrigger trigger = (loaded != null ? loaded : knowledge).trigger();
        return trigger == null || trigger.isMet(player);
    }

    @Override
    public boolean canUnlock(Player player, Knowledge knowledge) {
        return loaded(player, knowledge) != null && !hasUnlocked(player, knowledge) &&
                getMissingPrerequisites(player, knowledge).isEmpty() && isTriggerMet(player, knowledge);
    }

    @Override
    public List<Knowledge> unlockAutomatic(ServerPlayer player) {
        return KnowledgeManager.unlockAutomatic(player);
    }

    @Override
    public UnlockResult unlock(ServerPlayer player, Knowledge knowledge) {
        return KnowledgeManager.unlock(player, knowledge);
    }

    @Override
    public UnlockResult purchase(ServerPlayer player, Knowledge knowledge) {
        return KnowledgeManager.purchase(player, knowledge);
    }

    @Override
    public List<Knowledge> forceUnlock(ServerPlayer player, Knowledge knowledge) {
        return KnowledgeManager.forceUnlock(player, knowledge);
    }

    @Override
    public List<Knowledge> revoke(ServerPlayer player, Knowledge knowledge) {
        return KnowledgeManager.revoke(player, knowledge);
    }

    @Override
    public int revokeAll(ServerPlayer player) {
        return KnowledgeManager.revokeAll(player);
    }
}
