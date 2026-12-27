package io.pengudev.arcana.common.wand;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block that does something when clicked with any casting device, sneaking or not, before the device's own use.
 * Vanilla skips a block's own use when the player sneaks holding an item, so blocks that want sneak clicks too go
 * through this.
 */
public interface WandUsable {

    /**
     * Called on both sides when a casting device is used on the block.
     *
     * @return {@link InteractionResult#PASS} to let the device act as usual
     */
    InteractionResult useWand(BlockState state, Level level, BlockPos pos, Player player, ItemStack device,
                              BlockHitResult hit);
}
