package io.pengudev.arcana.common;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.aspect.item.ItemAspectLoader;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.SyncItemAspectsPacket;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeCommonEventListener {

    /** Reads the item aspect datapack files on world load and {@code /reload}. */
    @SubscribeEvent
    public static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new ItemAspectLoader(event.getServerResources().getRecipeManager()));
    }

    /** Works out item aspects once the server's tags are bound, which is after all data has loaded. */
    @SubscribeEvent
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            ItemAspects.resolve(event.getRegistryAccess());
        }
    }

    /** Sends item aspects to a player joining, or to everyone after {@code /reload}. */
    @SubscribeEvent
    public static void datapackSync(OnDatapackSyncEvent event) {
        List<SyncItemAspectsPacket> packets = SyncItemAspectsPacket.split(ItemAspects.all());
        ServerPlayer player = event.getPlayer();
        for (SyncItemAspectsPacket packet : packets) {
            if (player != null) {
                NetworkService.sendToPlayer(player, packet);
            } else {
                NetworkService.sendToAll(packet);
            }
        }
    }
}
