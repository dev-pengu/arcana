// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core.research;
//
// import com.google.common.collect.HashBasedTable;
// import com.google.common.collect.Table;
// import io.pengudev.arcana.api.corruption.Corruption;
//
// import java.util.UUID;
//
// public class CorruptionManager {
//
//     private final Table<UUID, Corruption.CorruptionType, Integer> corruptionTable = HashBasedTable.create();
//
//     public void wipe(UUID playerId) {
//         for (Corruption.CorruptionType type : Corruption.CorruptionType.values()) {
//             corruptionTable.remove(playerId, type);
//         }
//     }
//
//     public int getCorruptionTotal(UUID playerId) {
//         return getCorruptionCommon(playerId) + getCorruptionPerm(playerId) + getCorruptionTemp(playerId);
//     }
//
//     public void addCorruption(UUID playerId, Corruption.CorruptionType type, int amount) {
//         int existingCorruption = getCorruptionFromTable(playerId, type);
//         corruptionTable.put(playerId, type, Math.max(0, existingCorruption + amount));
//     }
//
//     public void setCorruption(UUID playerId, Corruption.CorruptionType type, int amount) {
//         corruptionTable.put(playerId, type, Math.max(0, amount));
//     }
//
//     public int getCorruptionPerm(UUID playerId) {
//         return getCorruptionFromTable(playerId, Corruption.CorruptionType.PERMANENT);
//     }
//
//     public int getCorruptionCommon(UUID playerId) {
//         return getCorruptionFromTable(playerId, Corruption.CorruptionType.COMMON);
//     }
//
//     public int getCorruptionTemp(UUID playerId) {
//         return getCorruptionFromTable(playerId, Corruption.CorruptionType.TEMPORARY);
//     }
//
//     private int getCorruptionFromTable(UUID playerId, Corruption.CorruptionType type) {
//         int known = 0;
//         if (!this.corruptionTable.contains(playerId, type)) {
//             this.corruptionTable.put(playerId, type, 0);
//         } else {
//             known = this.corruptionTable.get(playerId, type);
//         }
//         return known;
//     }
// }
