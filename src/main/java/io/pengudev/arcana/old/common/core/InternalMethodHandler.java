// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.corruption.Corruption.CorruptionType;
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.essence.EssenceList;
// import io.pengudev.arcana.common.core.research.ResearchManager;
// import java.util.UUID;
// import lombok.RequiredArgsConstructor;
// import net.minecraft.resources.ResourceLocation;
//
// @RequiredArgsConstructor
// public class InternalMethodHandler implements io.pengudev.arcana.api.InternalMethodHandler {
//
//   @Override
//   public boolean isResearchComplete(UUID playerId, ResourceLocation researchId) {
//     return ResearchManager.instance().isResearchComplete(playerId, researchId);
//   }
//
//   @Override
//   public boolean hasDiscoveredEssence(UUID playerId, Essence essence) {
//     return ArcanaMod.proxy.getEssenceManager().hasDiscoveredEssence(playerId, essence);
//   }
//
//   @Override
//   public EssenceList getDiscoveredEssences(UUID playerId) {
//     return ArcanaMod.proxy.getEssenceManager().getEssencesDiscovered(playerId);
//   }
//
//   @Override
//   public void addCorruptionToPlayer(UUID playerId, CorruptionType type, int amount) {
//     ArcanaMod.proxy.getCorruptionManager().addCorruption(playerId, type, amount);
//   }
// }
