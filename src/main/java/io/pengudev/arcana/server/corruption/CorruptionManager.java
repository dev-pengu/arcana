package io.pengudev.arcana.server.corruption;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.corruption.PlayerCorruption;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.CorruptionPacket;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.event.CorruptionEvent;
import io.pengudev.arcana.event.KnowledgeEvent;
import io.pengudev.arcana.module.CorruptionAPI;
import io.pengudev.arcana.server.research.KnowledgeManager;
import io.pengudev.arcana.server.research.KnowledgeSavedData;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Changes and reads players' corruption on the server. Every change is saved with the world, sent
 * to the player and posted as a {@link CorruptionEvent.Changed}. Unlocking forbidden knowledge adds
 * its corruption, and temporary corruption wears off here.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CorruptionManager {

    // TODO: corruption thresholds and the events they trigger (whispers, bad dreams, mobs, curses...),
    // going by the total; to be designed later. CorruptionEvent.Changed is the hook for them.

    public static int get(ServerPlayer player, CorruptionType type) {
        return corruptionOf(player).get(type);
    }

    public static int total(ServerPlayer player) {
        return corruptionOf(player).total();
    }

    public static int add(ServerPlayer player, CorruptionType type, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Can't add negative corruption: " + amount);
        }
        int now = (int) Math.min(Integer.MAX_VALUE, (long) get(player, type) + amount);
        set(player, type, now);
        return now;
    }

    public static int remove(ServerPlayer player, CorruptionType type, int amount) {
        if (!type.removable()) {
            throw new IllegalArgumentException(type.serializedName() + " corruption can't be removed");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("Can't remove negative corruption: " + amount);
        }
        int had = get(player, type);
        int taken = Math.min(had, amount);
        set(player, type, had - taken);
        return taken;
    }

    public static void set(ServerPlayer player, CorruptionType type, int amount) {
        PlayerCorruption corruption = corruptionOf(player);
        int before = corruption.get(type);
        corruption.set(type, amount);
        int after = corruption.get(type);
        if (before == after) {
            return;
        }
        KnowledgeSavedData.get(player.server).setDirty();
        sync(player);
        MinecraftForge.EVENT_BUS.post(new CorruptionEvent.Changed(player, type, before, after));
    }

    /** Removes all of a player's corruption, permanent included. Returns how much there was. */
    public static int reset(ServerPlayer player) {
        int total = total(player);
        for (CorruptionType type : CorruptionType.values()) {
            set(player, type, 0);
        }
        return total;
    }

    public static void sync(ServerPlayer player) {
        if (KnowledgeManager.canReceivePackets(player)) {
            NetworkService.sendToPlayer(player, new CorruptionPacket(corruptionOf(player).copy()));
        }
    }

    private static PlayerCorruption corruptionOf(ServerPlayer player) {
        return KnowledgeSavedData.get(player.server).corruption(player.getUUID());
    }

    @SubscribeEvent
    public static void knowledgeUnlocked(KnowledgeEvent.Unlocked event) {
        event.getKnowledge().corruption().forEach((type, amount) -> add(event.getEntity(), type, amount));
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player &&
                player.server.getTickCount() % CorruptionAPI.TEMPORARY_DECAY_TICKS == 0) {
            decay(player);
        }
    }

    /** Wears off one point of the player's temporary corruption, if they have any. */
    public static void decay(ServerPlayer player) {
        if (get(player, CorruptionType.TEMPORARY) > 0) {
            remove(player, CorruptionType.TEMPORARY, 1);
        }
    }
}
