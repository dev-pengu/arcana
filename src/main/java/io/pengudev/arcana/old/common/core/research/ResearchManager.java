// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core.research;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.essence.EssenceList;
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import io.pengudev.arcana.api.research.ResearchCategoryList;
// import io.pengudev.arcana.api.research.ResearchItem;
// import io.pengudev.arcana.api.research.ResearchTrigger;
// import io.pengudev.arcana.api.research.ResearchTrigger.EntityTrigger;
// import io.pengudev.arcana.api.research.ResearchTrigger.EssenceResearchTrigger;
// import io.pengudev.arcana.api.research.ResearchTrigger.ItemStackResearchTrigger;
//
// import java.util.ArrayList;
// import java.util.Arrays;
//
// import io.pengudev.arcana.common.core.network.ArcanaPacketHandler;
// import io.pengudev.arcana.common.core.network.ResearchCompletePacket;
// import java.util.HashMap;
// import java.util.Map;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.server.level.ServerPlayer;
// import net.minecraft.world.entity.EntityType;
// import net.minecraft.world.entity.player.Player;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.level.Level;
// import net.minecraftforge.network.PacketDistributor;
// import net.minecraftforge.registries.ForgeRegistries;
//
// import java.util.List;
// import java.util.Set;
// import java.util.UUID;
// import java.util.concurrent.ConcurrentHashMap;
// import java.util.concurrent.ConcurrentMap;
//
// public class ResearchManager {
//     private static final String RESEARCH_KEY = "arcana.research";
//     private static final String ESSENCE_KEY = "arcana.essences";
//     private static final String SCANNED_OBJ_KEY = "arcana.scan.objects";
//     private static final String SCANNED_ENT_KEY = "arcana.scan.entities";
//     private static final String SCANNED_PHE_KEY = "arcana.scan.phenomena";
//
//     private static ResearchManager instance;
//     public static ResearchManager instance() {
//         if (instance == null) {
//             instance = new ResearchManager();
//         }
//          return instance;
//     }
//
//     private final Map<UUID, List<ResourceLocation>> researchCompleted = new HashMap<>();
//
//     private final ConcurrentMap<UUID, Set<String>> completedResearch = new ConcurrentHashMap<>();
//
//     private final Set<ResearchItem> allHiddenResearch = null;
//     private final Set<ResearchItem> allResearch = null;
//
//     public ResearchManager() {}
//
//     public void wipe(UUID playerId) {
//         researchCompleted.remove(playerId);
//     }
//
//     public boolean createClue(Level level, Player player, Object clue, EssenceList essences) {
//         ArrayList<ResourceLocation> researchKeys = new ArrayList<>();
//
//         for (ResearchCategoryList categoryList : ArcanaRegistries.RESEARCH_CATEGORIES) {
//
//             itemLoop:
//             for (ResearchItem item : categoryList.getResearch().values()) {
//                 boolean valid = item.getId() != null && (item.isLost() || item.isHidden()) &&
//                         !isResearchComplete(player.getUUID(), item.getId());
//                 if (!valid) {
//                     continue;
//                 }
//                 List<ItemStackResearchTrigger> itemTriggers = Arrays.stream(item.getResearchTriggers())
//                         .flatMap(ResearchTrigger.select(ItemStackResearchTrigger.class)).toList();
//                 List<EntityTrigger> entityTriggers = Arrays.stream(item.getResearchTriggers())
//                         .flatMap(ResearchTrigger.select(EntityTrigger.class)).toList();
//                 List<EssenceResearchTrigger> essenceTriggers = Arrays.stream(item.getResearchTriggers())
//                         .flatMap(ResearchTrigger.select(EssenceResearchTrigger.class)).toList();
//                 if (clue instanceof ItemStack stack && !itemTriggers.isEmpty()) {
//                     for (ItemStackResearchTrigger trigger : itemTriggers) {
//                         if (trigger.trigger().is(stack.getItem())) {
//                             researchKeys.add(ForgeRegistries.ITEMS.getKey(stack.getItem()));
//                             continue itemLoop;
//                         }
//                     }
//                 } else if (clue instanceof EntityType<?> entityType && !entityTriggers.isEmpty()) {
//                     for (EntityTrigger trigger : entityTriggers) {
//                         if (trigger.trigger().equals(entityType)) {
//                             researchKeys.add(ForgeRegistries.ENTITY_TYPES.getKey(entityType));
//                             continue itemLoop;
//                         }
//                     }
//                 }
//
//                 if (essences != null && !essences.isEmpty() && !essenceTriggers.isEmpty()) {
//                     for (EssenceResearchTrigger trigger : essenceTriggers) {
//                         if (essences.getAmount(trigger.trigger()) > 0) {
//                             researchKeys.add(item.getId());
//                             break;
//                         }
//                     }
//                 }
//             }
//         }
//
//         if (!researchKeys.isEmpty()) {
//             ResourceLocation researchKey = researchKeys.get(level.random.nextInt(researchKeys.size()));
//             ArcanaPacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> (ServerPlayer) player), new ResearchCompletePacket(researchKey));
//             ArcanaMod.proxy.getResearchManager().completeResearch(player.getUUID(), researchKey);
//             return true;
//         } else {
//             return false;
//         }
//     }
//
//
//     public void completeResearch(UUID playerId, ResourceLocation researchId) {
//         List<ResourceLocation> known = getCompletedResearch(playerId);
//         known.add(researchId);
//         researchCompleted.put(playerId, known);
//     }
//
//     public List<ResourceLocation> getCompletedResearch(UUID playerId) {
//         List<ResourceLocation> known = researchCompleted.computeIfAbsent(playerId,
//             k -> new ArrayList<>());
//         return known;
//     }
//
//     public boolean isResearchComplete(UUID playerId, ResourceLocation researchId) {
//         List<ResourceLocation> known = getCompletedResearch(playerId);
//         return known.contains(researchId);
//     }
// }
