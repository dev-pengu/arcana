// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core.research;
//
// import com.google.common.collect.HashBasedTable;
// import com.google.common.collect.Table;
// import io.pengudev.arcana.api.research.ScanEvent.ScanType;
// import java.util.ArrayList;
// import java.util.List;
// import java.util.UUID;
// import net.minecraft.world.entity.Entity;
// import net.minecraft.world.entity.LivingEntity;
// import net.minecraft.world.entity.PowerableMob;
// import net.minecraft.world.entity.monster.Creeper;
// import net.minecraft.world.entity.player.Player;
// import net.minecraftforge.registries.ForgeRegistries;
//
// public class ScanManager {
//
//   private final Table<UUID, ScanType, List<String>> scanTable = HashBasedTable.create();
//
//
//   public void wipe(UUID playerId) {
//     for (ScanType type : ScanType.values()) {
//       scanTable.remove(playerId, type);
//     }
//   }
//
//   public List<String> getScansOfType(UUID playerId, ScanType type) {
//     List<String> scans = scanTable.get(playerId, type);
//     if (scans == null) {
//       scans = new ArrayList<>();
//       scanTable.put(playerId, type, scans);
//     }
//     return scans;
//   }
//
//   public void scan(UUID playerID, ScanType type, String identifier) {
//     List<String> scans = getScansOfType(playerID, type);
//     scans.add(identifier);
//     scanTable.put(playerID, type, scans);
//   }
//
//   public boolean isScanned(UUID playerID, ScanType type, String identifier) {
//     List<String> scans = getScansOfType(playerID, type);
//     return scans.contains(identifier);
//   }
//
//
//   private int generateEntityHash(Entity entity) {
//     String hash = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()).toString();
//
//     if (entity instanceof Player player) {
//       hash = "player_" + player.getStringUUID();
//     }
//     if (entity instanceof LivingEntity livingEntity) {
//       if (livingEntity.isBaby()) {
//         hash = hash + "CHILD";
//       }
//     }
//     if (entity instanceof PowerableMob) {
//       hash = hash + "POWERED";
//     }
//     if (entity instanceof Creeper creeper && creeper.isIgnited()) {
//       hash = hash + "IGNITED";
//     }
//     return hash.hashCode();
//   }
//
// }
