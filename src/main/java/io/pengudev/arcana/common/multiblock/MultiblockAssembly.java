package io.pengudev.arcana.common.multiblock;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.wand.VisCosts;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockMatch;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
 * reacts to that click as well. A multiblock with a {@linkplain Multiblock#visCost() vis cost} takes it from
 * the device clicked with first, and isn't assembled if the device can't pay. A multiblock that needs
 * {@linkplain Multiblock#knowledge() knowledge} isn't assembled by players without it; they are told so.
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
            if (multiblock.isActivator(held) && multiblock.uses(state)) {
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

    public static void assemble(Level level, BlockPos pos, Player player, ItemStack held,
                                List<Multiblock> candidates) {
        for (Multiblock multiblock : candidates) {
            Optional<MultiblockMatch> match = multiblock.find(level, pos);
            if (match.isPresent()) {
                if (!knows(player, multiblock)) {
                    player.displayClientMessage(WandText.UNKNOWN_MULTIBLOCK.get(multiblock.name()), true);
                } else if (pay(multiblock, player, held)) {
                    multiblock.former().form(level, match.get(), pos, player, held);
                } else {
                    player.displayClientMessage(WandText.NOT_ENOUGH_VIS_TO_ASSEMBLE.get(multiblock.name()), true);
                }
                return;
            }
        }
        for (Multiblock multiblock : candidates) {
            Component message = knows(player, multiblock) ? multiblock.incompleteMessage() : null;
            if (message != null) {
                player.displayClientMessage(message, true);
                return;
            }
        }
    }

    public static boolean knows(Player player, Multiblock multiblock) {
        for (ResourceLocation id : multiblock.knowledge()) {
            Knowledge knowledge = ArcanaAPI.get().knowledge().get(id);
            if (knowledge == null || !ArcanaAPI.get().knowledge().hasUnlocked(player, knowledge)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Takes the multiblock's vis cost, less the device's general and primal discounts, from the held device.
     * Free in creative. Returns false if the device can't pay.
     */
    private static boolean pay(Multiblock multiblock, Player player, ItemStack held) {
        if (multiblock.visCost().isEmpty() || player.getAbilities().instabuild) {
            return true;
        }
        AspectList cost = VisCosts.discounted(held, player, multiblock.visCost(), false);
        return held.getCapability(VisHandler.CAPABILITY).map(vis -> vis.consume(cost)).orElse(false);
    }
}
