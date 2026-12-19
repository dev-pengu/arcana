package io.pengudev.arcana.common.multiblock;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockMatch;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Assembles multiblocks: clicking a block that could be part of one with its activator finds the
 * structure and forms it, or tells the player it isn't complete. Neither the block nor the item
 * reacts to that click as well.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MultiblockAssembly {

    private MultiblockAssembly() {}

    @SubscribeEvent
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        List<Multiblock> candidates = new ArrayList<>();
        for (Multiblock multiblock : ArcanaMultiblocks.all()) {
            if (held.is(multiblock.activator()) && multiblock.uses(state)) {
                candidates.add(multiblock);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        event.setCanceled(true);
        if (level.isClientSide) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        event.setCancellationResult(InteractionResult.CONSUME);
        assemble(level, pos, event.getEntity(), held, candidates);
    }

    static void assemble(Level level, BlockPos pos, Player player, ItemStack held, List<Multiblock> candidates) {
        for (Multiblock multiblock : candidates) {
            Optional<MultiblockMatch> match = multiblock.find(level, pos);
            if (match.isPresent()) {
                multiblock.former().form(level, match.get(), pos, player, held);
                return;
            }
        }
        for (Multiblock multiblock : candidates) {
            Component message = multiblock.incompleteMessage();
            if (message != null) {
                player.displayClientMessage(message, true);
                return;
            }
        }
    }
}
