// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api;
//
// import io.pengudev.arcana.api.corruption.Corruption.CorruptionType;
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.essence.EssenceList;
// import java.util.UUID;
// import net.minecraft.resources.ResourceLocation;
//
// public interface InternalMethodHandler {
//
//   boolean isResearchComplete(UUID playerId, ResourceLocation researchId);
//
//   boolean hasDiscoveredEssence(UUID playerId, Essence essence);
//
//   EssenceList getDiscoveredEssences(UUID playerId);
//
//   void addCorruptionToPlayer(UUID playerId, CorruptionType type, int amount);
//
//
//   class NoOpInternalMethodHandler implements InternalMethodHandler {
//
//     @Override
//     public boolean isResearchComplete(UUID playerId, ResourceLocation researchId) {
//       return false;
//     }
//
//     @Override
//     public boolean hasDiscoveredEssence(UUID playerId, Essence essence) {
//       return false;
//     }
//
//     @Override
//     public EssenceList getDiscoveredEssences(UUID playerId) {
//       return new EssenceList();
//     }
//
//     @Override
//     public void addCorruptionToPlayer(UUID playerId, CorruptionType type, int amount) {
//
//     }
//   }
// }
