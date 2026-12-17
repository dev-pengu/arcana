package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.server.research.KnowledgeManager;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Sent when a player clicks purchase knowledge in the arcanum, to buy it with their research
 * points. The server checks everything again, so a client that is out of date can't buy what it
 * shouldn't. The player hears a chime when it works; the new knowledge and points reach their
 * client as usual.
 *
 * @param knowledge the id of the knowledge to buy
 */
public record PurchaseKnowledgePacket(ResourceLocation knowledge) implements ServerboundPacket {

    public static PurchaseKnowledgePacket decode(FriendlyByteBuf buf) {
        return new PurchaseKnowledgePacket(buf.readResourceLocation());
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(knowledge);
    }

    @Override
    public void handle(ServerPlayer sender) {
        Knowledge loaded = ResearchData.server().knowledge().get(knowledge);
        if (loaded != null && KnowledgeManager.purchase(sender, loaded) == UnlockResult.UNLOCKED) {
            sender.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
