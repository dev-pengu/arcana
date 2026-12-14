// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.wand;
//
// import net.minecraft.core.BlockPos;
// import net.minecraft.core.Direction;
// import net.minecraft.world.entity.player.Player;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.level.Level;
// import net.minecraft.world.level.block.Block;
//
// public record WandTriggerEvent(int id, WandTriggerManager manager, Block block) {
//
//     public boolean perform(Level level, ItemStack wand, Player player, BlockPos pos, Direction direction) {
//         return manager.perform(level, wand, player, pos, direction, id);
//     }
// }
