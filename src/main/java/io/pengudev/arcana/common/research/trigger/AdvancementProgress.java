package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.Persistable;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.server.research.KnowledgeManager;
import io.pengudev.arcana.server.research.TriggerManager;

import net.minecraft.advancements.Advancement;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which of the advancements named by {@link AdvancementTrigger}s each player has earned. Vanilla keeps
 * the progress, so Arcana saves nothing, but it sends it to the client itself: vanilla only sends
 * advancements the player can see, leaving out ones with no display and hidden ones not yet earned.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AdvancementProgress implements TriggerProgress<Persistable> {

    public static final AdvancementProgress INSTANCE = new AdvancementProgress();

    /** The advancements the local player has earned, of those triggers name, as the server last sent them. */
    private volatile Set<ResourceLocation> client = Set.of();

    private AdvancementProgress() {}

    @Override
    public ResourceLocation type() {
        return AdvancementTrigger.TYPE;
    }

    public static boolean isDone(ServerPlayer player, ResourceLocation id) {
        Advancement found = player.server.getAdvancements().getAdvancement(id);
        return found != null && player.getAdvancements().getOrStartProgress(found).isDone();
    }

    public boolean isDoneOnClient(ResourceLocation id) {
        return client.contains(id);
    }

    @SubscribeEvent
    public static void advancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        ResourceLocation id = event.getAdvancement().getId();
        if (event.getEntity() instanceof ServerPlayer player && named().contains(id)) {
            List<Knowledge> waiting = new ArrayList<>();
            Set<ResourceLocation> unlocked = KnowledgeManager.unlockedIds(player);
            for (Knowledge knowledge : ResearchData.server().knowledge().values()) {
                if (knowledge.triggered() && !unlocked.contains(knowledge.id()) &&
                        !KnowledgeTriggers.isMetWithout(knowledge.trigger(), player, id)) {
                    waiting.add(knowledge);
                }
            }
            TriggerManager.changed(player, INSTANCE, waiting);
        }
    }

    @SubscribeEvent
    public static void advancementProgressed(AdvancementEvent.AdvancementProgressEvent event) {
        if (event.getProgressType() == AdvancementEvent.AdvancementProgressEvent.ProgressType.REVOKE &&
                event.getEntity() instanceof ServerPlayer player && named().contains(event.getAdvancement().getId())) {
            TriggerManager.sync(player, INSTANCE, false);
        }
    }

    private static Set<ResourceLocation> named() {
        return KnowledgeTriggers.advancements(ResearchData.server().knowledge().values());
    }

    private static Set<ResourceLocation> done(ServerPlayer player) {
        Set<ResourceLocation> done = new HashSet<>();
        for (ResourceLocation advancement : named()) {
            if (isDone(player, advancement)) {
                done.add(advancement);
            }
        }
        return done;
    }

    @Override
    public void write(ServerPlayer player, FriendlyByteBuf buf) {
        buf.writeCollection(done(player), FriendlyByteBuf::writeResourceLocation);
    }

    @Override
    public void read(FriendlyByteBuf buf) {
        client = Set.copyOf(buf.readCollection(HashSet::new, FriendlyByteBuf::readResourceLocation));
    }

    @Override
    public Collection<String> list(ServerPlayer player) {
        return done(player).stream().map(ResourceLocation::toString).sorted().toList();
    }
}
