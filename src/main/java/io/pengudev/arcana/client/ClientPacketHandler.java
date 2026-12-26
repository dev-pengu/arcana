package io.pengudev.arcana.client;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.client.corruption.ClientCorruption;
import io.pengudev.arcana.client.research.ClientKnowledge;
import io.pengudev.arcana.client.research.ClientResearchPoints;
import io.pengudev.arcana.client.research.ClientScans;
import io.pengudev.arcana.client.toast.AspectDiscoveredToast;
import io.pengudev.arcana.client.toast.KnowledgeGainedToast;
import io.pengudev.arcana.client.toast.StudyToast;
import io.pengudev.arcana.common.aspect.AspectTables;
import io.pengudev.arcana.common.aspect.RegistryAspects;
import io.pengudev.arcana.common.aspect.entity.EntityAspects;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.aspect.item.ItemAspects.Source;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import io.pengudev.arcana.common.network.packet.CorruptionPacket;
import io.pengudev.arcana.common.network.packet.DiscoveredAspectsPacket;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket;
import io.pengudev.arcana.common.network.packet.RequestKnowledgeSyncPacket;
import io.pengudev.arcana.common.network.packet.ResearchPointsPacket;
import io.pengudev.arcana.common.network.packet.ScanLackingPacket;
import io.pengudev.arcana.common.network.packet.ScanToastPacket;
import io.pengudev.arcana.common.network.packet.ScansPacket;
import io.pengudev.arcana.common.network.packet.SyncEntityAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncItemAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncKnowledgePacket;
import io.pengudev.arcana.common.network.packet.SyncRegistryAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncResearchDataPacket;
import io.pengudev.arcana.common.network.packet.SyncResearchDataPacket.File;
import io.pengudev.arcana.common.network.packet.TriggerProgressPacket;
import io.pengudev.arcana.common.network.packet.WornDiscountsPacket;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.common.research.trigger.TriggerProgress;
import io.pengudev.arcana.common.wand.WornDiscounts;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerKnowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Client side packet logic, kept out of the packet classes so that they can be loaded on a dedicated server.
 * {@link NetworkService} hands every packet a client receives to {@link #handle}, only on a client.
 */
public class ClientPacketHandler {

    private static final Map<Class<?>, Consumer<?>> HANDLERS = new HashMap<>();

    /** Item aspects received so far from a sync split across several packets. */
    private static final BufferedPacketAccumulator<Item, ItemAspects.Source, Map<Item, Source>> itemAspectsAccumulator = BufferedPacketAccumulator.<Item, ItemAspects.Source, Map<Item, Source>>builder()
            .dataBuilder(Map::putAll)
            .dataConsumer(ItemAspects::set)
            .build();

    /** Research data files received so far from a sync split across several packets. */
    private static final BufferedPacketAccumulator<SyncResearchDataPacket.Kind, Map<ResourceLocation, JsonElement>, List<File>> researchAccumulator = BufferedPacketAccumulator.<SyncResearchDataPacket.Kind, Map<ResourceLocation, JsonElement>, List<File>>builder()
            .dataBuilder((map, files) -> {
                for (File file : files) {
                    map.computeIfAbsent(file.kind(), kind -> new HashMap<>())
                            .put(file.id(), JsonParser.parseString(file.json()));
                }
            })
            .dataConsumer(map -> ResearchData.setClient(ResearchData.build(
                    map.getOrDefault(SyncResearchDataPacket.Kind.KNOWLEDGE, Map.of()),
                    map.getOrDefault(SyncResearchDataPacket.Kind.TAB, Map.of()),
                    map.getOrDefault(SyncResearchDataPacket.Kind.ENTRY, Map.of()))))
            .build();

    static {
        on(SyncItemAspectsPacket.class, itemAspectsAccumulator::accumulate);
        on(SyncEntityAspectsPacket.class, packet -> EntityAspects.setSynced(packet.entries()));
        on(SyncRegistryAspectsPacket.class, packet -> {
            RegistryAspects<?> table = AspectTables.byId(packet.table());
            if (table != null) {
                table.setSynced(packet.entries());
            }
        });
        on(SyncResearchDataPacket.class, researchAccumulator::accumulate);
        on(SyncKnowledgePacket.class, packet -> {
            ClientKnowledge.set(packet.unlocked());
            RecipeViewerKnowledge.refresh();
        });
        on(ResearchPointsPacket.class, packet -> ClientResearchPoints.apply(packet.points(), packet.replace()));
        on(DiscoveredAspectsPacket.class, packet -> {
            ClientResearchPoints.applyDiscovered(packet.aspects(), packet.replace());
            ClientScans.setLacking(null);
            RecipeViewerAspects.refresh();
            if (packet.announce()) {
                AspectDiscoveredToast.show(packet.aspects());
            }
        });
        on(ScansPacket.class, packet -> {
            ClientScans.apply(packet.targets(), packet.replace());
            RecipeViewerKnowledge.refresh();
        });
        on(CorruptionPacket.class, packet -> ClientCorruption.set(packet.corruption()));
        on(WornDiscountsPacket.class, packet -> WornDiscounts.setClient(packet.discounts()));
        on(TriggerProgressPacket.class, packet -> {
            TriggerProgress<?> progress = KnowledgeTriggers.progress(packet.type());
            if (progress != null) {
                progress.read(packet.payloadBuf());
            }
            if (packet.study()) {
                StudyToast.show();
            }
        });
        on(ScanLackingPacket.class, packet -> ClientScans.setLacking(packet.targets()));
        on(ScanToastPacket.class, packet -> {
            KnowledgeGainedToast.show(packet.points());
            if (packet.study()) {
                StudyToast.show();
            }
        });
        on(KnowledgeDeltaPacket.class, packet -> {
            ClientKnowledge.DeltaResult result = ClientKnowledge.applyDelta(packet.deltas(),
                    packet.checksum());
            if (result == ClientKnowledge.DeltaResult.REQUEST_SYNC) {
                ArcanaMod.log().warn("Knowledge out of sync with the server, asking for a full sync");
                NetworkService.sendToServer(new RequestKnowledgeSyncPacket());
            } else {
                RecipeViewerKnowledge.refresh();
            }
        });
    }

    private static <T extends NetPacket> void on(Class<T> type, Consumer<T> handler) {
        HANDLERS.put(type, handler);
    }

    @SuppressWarnings("unchecked")
    public static void handle(NetPacket packet) {
        Consumer<NetPacket> handler = (Consumer<NetPacket>) HANDLERS.get(packet.getClass());
        if (handler == null) {
            throw new IllegalStateException("No client handler for " + packet.getClass().getSimpleName());
        }
        handler.accept(packet);
    }

    public static void checkHandlers() {
        for (Class<?> type : NetworkService.clientbound()) {
            if (!HANDLERS.containsKey(type)) {
                throw new IllegalStateException("No client handler for " + type.getSimpleName());
            }
        }
    }
}
