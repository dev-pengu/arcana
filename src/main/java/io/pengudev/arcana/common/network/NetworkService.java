package io.pengudev.arcana.common.network;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.ClientPacketHandler;
import io.pengudev.arcana.common.network.packet.CloseArcanumPacket;
import io.pengudev.arcana.common.network.packet.CorruptionPacket;
import io.pengudev.arcana.common.network.packet.DiscoveredAspectsPacket;
import io.pengudev.arcana.common.network.packet.KnowledgeDeltaPacket;
import io.pengudev.arcana.common.network.packet.PurchaseKnowledgePacket;
import io.pengudev.arcana.common.network.packet.RequestKnowledgeSyncPacket;
import io.pengudev.arcana.common.network.packet.ResearchPointsPacket;
import io.pengudev.arcana.common.network.packet.ResearchTableActionPacket;
import io.pengudev.arcana.common.network.packet.ScanItemPacket;
import io.pengudev.arcana.common.network.packet.ScanLackingPacket;
import io.pengudev.arcana.common.network.packet.ScanToastPacket;
import io.pengudev.arcana.common.network.packet.ScansPacket;
import io.pengudev.arcana.common.network.packet.SyncEntityAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncItemAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncKnowledgePacket;
import io.pengudev.arcana.common.network.packet.SyncRegistryAspectsPacket;
import io.pengudev.arcana.common.network.packet.SyncResearchDataPacket;
import io.pengudev.arcana.common.network.packet.TriggerProgressPacket;
import io.pengudev.arcana.common.network.packet.WornDiscountsPacket;
import io.pengudev.arcana.common.network.packet.WriteResearchNotePacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public class NetworkService {

    private static final String PROTOCOL_VERSION = "1.0.0";
    private static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(Constants.resource("network"),
            () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    private static int nextPacketId = 0;

    public static void sendToServer(NetPacket packet) {
        INSTANCE.sendToServer(packet);
    }

    public static void sendToPlayersInLevel(ResourceKey<Level> level, NetPacket packet) {
        INSTANCE.send(PacketDistributor.DIMENSION.with(() -> level), packet);
    }

    public static void sendToPlayersNearPoint(PacketDistributor.TargetPoint point, NetPacket packet) {
        INSTANCE.send(PacketDistributor.NEAR.with(() -> point), packet);
    }

    public static void sendToAllPlayersTrackingEntity(Entity entity, boolean includeSelf, NetPacket packet) {
        INSTANCE.send(includeSelf ? PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity) :
                PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
    }

    public static void sendToAllPlayersTrackingChunk(LevelChunk chunk, NetPacket packet) {
        INSTANCE.send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), packet);
    }

    public static void sendToAll(NetPacket packet) {
        INSTANCE.send(PacketDistributor.ALL.noArg(), packet);
    }

    public static void sendToPlayer(ServerPlayer player, NetPacket packet) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    /**
     * A packet. Ones sent to clients are handled by {@link ClientPacketHandler}, which holds all client side packet
     * logic; ones sent to the server are {@link ServerboundPacket}s and handle themselves.
     */
    public interface NetPacket {

        void encode(FriendlyByteBuf buffer);
    }

    /** A packet sent to the server, handled on the server thread for the player who sent it. */
    public interface ServerboundPacket extends NetPacket {

        void handle(ServerPlayer sender);
    }

    /** The packets that may be sent to clients, for {@link ClientPacketHandler} to check it handles them all. */
    private static final Set<Class<? extends NetPacket>> CLIENTBOUND = new HashSet<>();

    public static Set<Class<? extends NetPacket>> clientbound() {
        return Collections.unmodifiableSet(CLIENTBOUND);
    }

    /** Registers a packet; a null direction means it goes both ways. */
    private static <T extends NetPacket> void register(Class<T> clazz, Function<FriendlyByteBuf, T> decode,
                                                       @Nullable NetworkDirection direction) {
        if (direction != NetworkDirection.PLAY_TO_SERVER) {
            CLIENTBOUND.add(clazz);
        }
        if (direction != NetworkDirection.PLAY_TO_CLIENT && !ServerboundPacket.class.isAssignableFrom(clazz)) {
            throw new IllegalArgumentException(clazz.getSimpleName() + " is sent to the server but can't handle it");
        }
        INSTANCE.registerMessage(nextPacketId++, clazz, NetPacket::encode, decode, (packet, supplier) -> {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer sender = context.getSender();
            context.enqueueWork(() -> {
                if (sender != null) {
                    if (packet instanceof ServerboundPacket serverbound) {
                        serverbound.handle(sender);
                    }
                } else if (FMLEnvironment.dist.isClient()) {
                    ClientPacketHandler.handle(packet);
                }
            });
            context.setPacketHandled(true);
        }, Optional.ofNullable(direction));
    }

    public static void init() {
        register(SyncItemAspectsPacket.class, SyncItemAspectsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(SyncEntityAspectsPacket.class, SyncEntityAspectsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(SyncRegistryAspectsPacket.class, SyncRegistryAspectsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(SyncResearchDataPacket.class, SyncResearchDataPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(SyncKnowledgePacket.class, SyncKnowledgePacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(KnowledgeDeltaPacket.class, KnowledgeDeltaPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(ResearchPointsPacket.class, ResearchPointsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(DiscoveredAspectsPacket.class, DiscoveredAspectsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(ScansPacket.class, ScansPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(ScanToastPacket.class, ScanToastPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(ScanLackingPacket.class, ScanLackingPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(TriggerProgressPacket.class, TriggerProgressPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(CorruptionPacket.class, CorruptionPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(WornDiscountsPacket.class, WornDiscountsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(RequestKnowledgeSyncPacket.class, RequestKnowledgeSyncPacket::decode,
                NetworkDirection.PLAY_TO_SERVER);
        register(CloseArcanumPacket.class, CloseArcanumPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(PurchaseKnowledgePacket.class, PurchaseKnowledgePacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(WriteResearchNotePacket.class, WriteResearchNotePacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(ResearchTableActionPacket.class, ResearchTableActionPacket::decode,
                NetworkDirection.PLAY_TO_SERVER);
        register(ScanItemPacket.class, ScanItemPacket::decode, NetworkDirection.PLAY_TO_SERVER);
    }
}
