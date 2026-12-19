package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.ResearchNotes;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Sent when a player clicks research knowledge in the arcanum, to write a research note for it.
 * The server checks everything again. The player hears a quill scratching when it works.
 *
 * @param knowledge the id of the knowledge to write a note for
 */
public record WriteResearchNotePacket(ResourceLocation knowledge) implements ServerboundPacket {

    public static WriteResearchNotePacket decode(FriendlyByteBuf buf) {
        return new WriteResearchNotePacket(buf.readResourceLocation());
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(knowledge);
    }

    @Override
    public void handle(ServerPlayer sender) {
        if (ResearchNotes.write(sender, ResearchData.server().knowledge().get(knowledge)) == ResearchNotes.Check.OK) {
            sender.playNotifySound(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
