package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.server.research.KnowledgeManager;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CompletedResearchNoteItem extends ResearchNoteItem {

    public CompletedResearchNoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        UnlockResult result = learn(serverPlayer, stack);
        if (result == UnlockResult.UNLOCKED) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.5F, 1.4F);
        }
        Component message = message(result, ResearchNoteItem.knowledge(stack));
        player.displayClientMessage(message, true);
        return result == UnlockResult.UNLOCKED ? InteractionResultHolder.consume(stack) :
                InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(ScribingText.NOTE_USE_HINT.get().withStyle(ChatFormatting.DARK_AQUA));
    }

    public static UnlockResult learn(ServerPlayer player, ItemStack note) {
        ResourceLocation id = ResearchNoteItem.knowledge(note);
        Knowledge knowledge = id != null ? ArcanaAPI.get().knowledge().get(id) : null;
        return knowledge == null ? UnlockResult.NOT_LOADED : KnowledgeManager.unlock(player, knowledge);
    }

    private static Component message(UnlockResult result, @Nullable ResourceLocation id) {
        Component name = id == null ? null : ResearchNotes.entryName(id, false);
        if (name == null) {
            name = Component.literal(String.valueOf(id));
        }
        return switch (result) {
            case UNLOCKED -> ScribingText.NOTE_LEARNED.get(name).withStyle(ChatFormatting.LIGHT_PURPLE);
            case ALREADY_UNLOCKED -> ScribingText.NOTE_ALREADY_KNOWN.get(name).withStyle(ChatFormatting.GRAY);
            case MISSING_PREREQUISITES, TRIGGER_NOT_MET -> ScribingText.NOTE_NOT_READY.get(name)
                    .withStyle(ChatFormatting.RED);
            default -> ScribingText.NOTE_CANNOT_LEARN.get(name).withStyle(ChatFormatting.RED);
        };
    }
}
