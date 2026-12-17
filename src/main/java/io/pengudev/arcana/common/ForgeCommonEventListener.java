package io.pengudev.arcana.common;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.aspect.item.ItemAspectLoader;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.SyncItemAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncResearchDataPacket;
import io.pengudev.arcana.common.registry.ArcanaCommands;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.ResearchDataLoader;
import io.pengudev.arcana.server.research.KnowledgeManager;
import io.pengudev.arcana.server.research.ResearchPointsManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.List;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeCommonEventListener {

    /** Reads the item aspect datapack files on world load and {@code /reload}. */
    @SubscribeEvent
    public static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new ItemAspectLoader(event.getServerResources().getRecipeManager()));
        event.addListener(new ResearchDataLoader());
    }

    /** Works out item aspects once the server's tags are bound, which is after all data has loaded. */
    @SubscribeEvent
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            ItemAspects.resolve(event.getRegistryAccess());
        }
    }

    /** Sends item aspects and research data to a player joining, or to everyone after {@code /reload}. */
    @SubscribeEvent
    public static void datapackSync(OnDatapackSyncEvent event) {
        ServerPlayer player = event.getPlayer();
        send(player, SyncItemAspectsPacket.split(ItemAspects.all()));
        send(player, SyncResearchDataPacket.split(ResearchData.server()));
    }

    /** Sends a player the knowledge they have unlocked and their research points when they log in. */
    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KnowledgeManager.sync(player);
            ResearchPointsManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KnowledgeManager.playerLoggedOut(player);
            ArcanumItem.closeHeld(player);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        ArcanaCommands.register(event.getDispatcher());
    }

    /** Sends packets to one player, or to everyone if {@code player} is null. */
    private static void send(@Nullable ServerPlayer player, List<? extends NetworkService.NetPacket> packets) {
        for (NetworkService.NetPacket packet : packets) {
            if (player != null) {
                NetworkService.sendToPlayer(player, packet);
            } else {
                NetworkService.sendToAll(packet);
            }
        }
    }
}
