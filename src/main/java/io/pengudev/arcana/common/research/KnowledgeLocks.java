package io.pengudev.arcana.common.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.recipe.RecipeKnowledge;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Stops players using {@linkplain KnowledgeLocked knowledge-locked} blocks and items without the knowledge they need,
 * telling them so over the hotbar. It checks on both sides, against the client's synced knowledge there, so the two
 * agree on what happened.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KnowledgeLocks {

    public static boolean canUse(Player player, Object blockOrItem) {
        return !(blockOrItem instanceof KnowledgeLocked locked) ||
                RecipeKnowledge.knowsAll(player, locked.requiredKnowledge());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        BlockState state = event.getLevel().getBlockState(event.getPos());
        boolean usesBlock = !player.isSecondaryUseActive() ||
                player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
        if (usesBlock && !canUse(player, state.getBlock())) {
            event.setUseBlock(Event.Result.DENY);
            tell(player, state.getBlock().getName());
        }
        if (!canUse(player, held.getItem())) {
            event.setUseItem(Event.Result.DENY);
            tell(player, held.getHoverName());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack held = event.getItemStack();
        if (!canUse(event.getEntity(), held.getItem())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            tell(event.getEntity(), held.getHoverName());
        }
    }

    public static boolean check(Player player, Object blockOrItem, Component name) {
        if (canUse(player, blockOrItem)) {
            return true;
        }
        tell(player, name);
        return false;
    }

    private static void tell(Player player, Component name) {
        if (!player.level().isClientSide) {
            player.displayClientMessage(KnowledgeText.MISSING.text(name), true);
        }
    }
}
