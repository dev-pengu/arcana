package io.pengudev.arcana.common.research;

import io.pengudev.arcana.module.ResearchAPI;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.ResearchEntry;
import io.pengudev.arcana.research.arcanum.Tab;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Implementation of the research API module. See {@link ResearchAPI} for what the player states mean. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResearchApiImpl implements ResearchAPI {

    public static final ResearchApiImpl INSTANCE = new ResearchApiImpl();

    @Override
    public @Nullable Tab getTab(ResourceLocation id) {
        return ResearchData.current().tabs().get(id);
    }

    @Override
    public List<Tab> getTabs() {
        return List.copyOf(ResearchData.current().tabs().values());
    }

    @Override
    public @Nullable ResearchEntry getEntry(ResourceLocation id) {
        return ResearchData.current().entries().get(id);
    }

    @Override
    public List<ResearchEntry> getEntries() {
        return List.copyOf(ResearchData.current().entries().values());
    }

    @Override
    public List<ResearchEntry> getEntries(Tab tab) {
        return ResearchData.current().entriesByTab().getOrDefault(tab.id(), List.of());
    }

    @Override
    public boolean isTabUnlocked(Player player, Tab tab) {
        return isTabUnlocked(KnowledgeApiImpl.unlockedIds(player), tab);
    }

    @Override
    public boolean isUnlocked(Player player, ResearchEntry entry) {
        return isUnlocked(KnowledgeApiImpl.unlockedIds(player), entry);
    }

    @Override
    public boolean isAvailable(Player player, ResearchEntry entry) {
        return isAvailable(KnowledgeApiImpl.unlockedIds(player), entry);
    }

    @Override
    public boolean isVisible(Player player, ResearchEntry entry) {
        return isVisible(KnowledgeApiImpl.unlockedIds(player), entry);
    }

    @Override
    public List<ResearchEntry> getVisibleEntries(Player player, Tab tab) {
        Set<ResourceLocation> ids = KnowledgeApiImpl.unlockedIds(player);
        if (!isTabUnlocked(ids, tab)) {
            return List.of();
        }
        return ResearchData.forSide(player.level().isClientSide).entriesByTab()
                .getOrDefault(tab.id(), List.of()).stream()
                .filter(entry -> isVisible(ids, entry))
                .toList();
    }

    private static boolean has(Set<ResourceLocation> ids, @Nullable Knowledge knowledge) {
        return knowledge == null || ids.contains(knowledge.id());
    }

    private static boolean isTabUnlocked(Set<ResourceLocation> ids, Tab tab) {
        return has(ids, tab.unlockKnowledge());
    }

    private static boolean isUnlocked(Set<ResourceLocation> ids, ResearchEntry entry) {
        return isTabUnlocked(ids, entry.arcanumTab()) && has(ids, entry.knowledge());
    }

    private static boolean isAvailable(Set<ResourceLocation> ids, ResearchEntry entry) {
        if (!isTabUnlocked(ids, entry.arcanumTab())) {
            return false;
        }
        if (entry.parents().isEmpty()) {
            return true;
        }
        Predicate<ResearchEntry> parentUnlocked = parent -> isUnlocked(ids, parent);
        return entry.showWhenAnyParentUnlocked() ?
                entry.parents().stream().anyMatch(parentUnlocked) :
                entry.parents().stream().allMatch(parentUnlocked);
    }

    private static boolean isVisible(Set<ResourceLocation> ids, ResearchEntry entry) {
        return isUnlocked(ids, entry) ||
                (!entry.isSecret() && (isAvailable(ids, entry) || !entry.hidden()));
    }
}
