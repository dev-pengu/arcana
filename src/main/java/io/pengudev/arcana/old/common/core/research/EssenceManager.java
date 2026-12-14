// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core.research;
//
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.essence.EssenceList;
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import io.pengudev.arcana.api.registry.EssenceRegistry;
//
// import java.util.Arrays;
// import java.util.HashMap;
// import java.util.HashSet;
// import java.util.List;
// import java.util.Map;
// import java.util.UUID;
//
// public class EssenceManager {
//
//     private final Map<UUID, EssenceList> essencesDiscovered = new HashMap<>();
//
//
//     public void wipe(UUID playerId) {
//         essencesDiscovered.remove(playerId);
//     }
//
//     public EssenceList getEssencesDiscovered(UUID playerId) {
//         EssenceList known = essencesDiscovered.get(playerId);
//         List<Essence> primals = ((EssenceRegistry) ArcanaRegistries.ESSENCE).getPrimalEssences();
//         if (known == null || known.size() <= primals.size()) {
//             addEssence(playerId, primals.toArray(new Essence[0]));
//             known = essencesDiscovered.get(playerId);
//         }
//         return known;
//     }
//
//     public boolean hasDiscoveredEssence(UUID playerId, Essence essence) {
//         return getEssencesDiscovered(playerId).containsEssence(essence);
//     }
//
//     public boolean hasDiscoveredComponentEssences(UUID player, Essence essence) {
//         if (essence == null) {
//             return false;
//         } else {
//             Essence[] components = essence.getComponents();
//             if (components == null) {
//                 return true;
//             } else {
//                 return new HashSet<>(Arrays.asList(getEssencesDiscovered(player).getEssences())).containsAll(Arrays.asList(components));
//             }
//         }
//     }
//
//     public boolean addDiscoveredEssence(UUID playerId, Essence essence) {
//         EssenceList known = getEssencesDiscovered(playerId);
//         if (!known.containsEssence(essence)) {
//             known.add(essence, 0);
//             essencesDiscovered.put(playerId, known);
//             return true;
//         } else {
//             return false;
//         }
//     }
//
//     private void addEssence(UUID playerId, Essence... essences) {
//         EssenceList known = essencesDiscovered.get(playerId);
//         if (known == null) {
//             known = new EssenceList();
//         }
//
//         for (Essence essence : essences) {
//             if (!known.containsEssence(essence)) {
//                 known.add(essence, 0);
//             }
//         }
//         essencesDiscovered.put(playerId, known);
//     }
//
//     public short getEssencePool(UUID playerId, Essence essence) {
//         EssenceList known = getEssencesDiscovered(playerId);
//         return known != null ? (short) known.getAmount(essence) : 0;
//     }
//
//     public boolean addEssenceToPool(UUID playerId, Essence essence, short amount) {
//         EssenceList known = getEssencesDiscovered(playerId);
//         if (known == null) {
//             known = new EssenceList();
//         }
//
//         if (essence != null && amount != 0) {
//             boolean updated = false;
//             if (amount > 0) {
//                 known.add(essence, amount);
//                 updated = true;
//             } else if (known.getAmount(essence) > 0) {
//                 known.reduce(essence, -amount);
//                 updated = true;
//             }
//
//             if (updated) {
//                 essencesDiscovered.put(playerId, known);
//             }
//
//             return updated;
//         } else {
//             return false;
//         }
//     }
//
//     public boolean setEssencePool(UUID playerId, Essence essence, short amount) {
//         EssenceList known = getEssencesDiscovered(playerId);
//         if (known == null) {
//             known = new EssenceList();
//         }
//
//         if (essence != null) {
//             known.remove(essence);
//             known.add(essence, amount);
//             essencesDiscovered.put(playerId, known);
//             return true;
//         } else {
//             return false;
//         }
//     }
// }
