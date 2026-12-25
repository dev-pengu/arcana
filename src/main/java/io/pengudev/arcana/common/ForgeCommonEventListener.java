package io.pengudev.arcana.common;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.aspect.AspectTables;
import io.pengudev.arcana.common.aspect.RegistryAspects;
import io.pengudev.arcana.common.aspect.entity.EntityAspects;
import io.pengudev.arcana.common.aspect.item.ItemAspectLoader;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.SyncEntityAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncItemAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncRegistryAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncResearchDataPacket;
import io.pengudev.arcana.common.node.NodeAspectWeights;
import io.pengudev.arcana.common.registry.ArcanaCommands;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.ResearchDataLoader;
import io.pengudev.arcana.common.wand.WornDiscounts;
import io.pengudev.arcana.server.corruption.CorruptionManager;
import io.pengudev.arcana.server.research.KnowledgeManager;
import io.pengudev.arcana.server.research.ResearchPointsManager;
import io.pengudev.arcana.server.research.ScanManager;
import io.pengudev.arcana.server.research.ScannerTracker;
import io.pengudev.arcana.server.research.TriggerManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.List;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeCommonEventListener {

    /** Reads the aspect and research datapack files on world load and {@code /reload}. */
    @SubscribeEvent
    public static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new ItemAspectLoader(event.getServerResources().getRecipeManager()));
        event.addListener(new EntityAspects());
        AspectTables.ALL.forEach(event::addListener);
        event.addListener(new ResearchDataLoader());
        event.addListener(new NodeAspectWeights());
    }

    /**
     * Works out item, block, potion and enchantment aspects once the server's tags are bound, which is after all data
     * has loaded.
     */
    @SubscribeEvent
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            ItemAspects.resolve(event.getRegistryAccess());
            EntityAspects.clearResolved();
            AspectTables.ALL.forEach(RegistryAspects::resolve);
        }
    }

    /**
     * Sends item, entity, block, potion and enchantment aspects and research data to a player joining, or to everyone
     * after
     * {@code /reload}.
     */
    @SubscribeEvent
    public static void datapackSync(OnDatapackSyncEvent event) {
        ServerPlayer player = event.getPlayer();
        send(player, SyncItemAspectsPacket.split(ItemAspects.all()));
        send(player, List.of(new SyncEntityAspectsPacket(EntityAspects.all())));
        send(player, AspectTables.ALL.stream().map(SyncRegistryAspectsPacket::of).toList());
        send(player, SyncResearchDataPacket.split(ResearchData.server()));
        if (player == null) {
            event.getPlayerList().getPlayers().forEach(TriggerManager::sync);
            event.getPlayerList().getPlayers().forEach(KnowledgeManager::unlockAutomatic);
        }
    }

    /**
     * Sends a player their knowledge, research points, scans and trigger progress when they log in, and unlocks any
     * automatic knowledge that a {@code /reload} made unlockable while they were away.
     */
    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KnowledgeManager.sync(player);
            ResearchPointsManager.sync(player);
            ScanManager.sync(player);
            TriggerManager.sync(player);
            CorruptionManager.sync(player);
            WornDiscounts.update(player);
            KnowledgeManager.unlockAutomatic(player);
        }
    }

    @SubscribeEvent
    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KnowledgeManager.playerLoggedOut(player);
            ScannerTracker.stop(player);
            ArcanumItem.closeHeld(player);
            WornDiscounts.remove(player);
        }
    }

    @SubscribeEvent
    public static void equipmentChanged(LivingEquipmentChangeEvent event) {
        if (event.getSlot().getType() == EquipmentSlot.Type.ARMOR && event.getEntity() instanceof ServerPlayer player) {
            WornDiscounts.update(player);
        }
    }

    @SubscribeEvent
    public static void playerRespawned(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WornDiscounts.update(player);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        ArcanaCommands.register(event.getDispatcher(), event.getBuildContext());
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
