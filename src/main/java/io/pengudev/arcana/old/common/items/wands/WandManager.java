// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.items.wands;
//
// import com.google.common.collect.HashBasedTable;
// import com.google.common.collect.Table;
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import io.pengudev.arcana.api.wand.WandTriggerManager;
// import net.minecraft.core.BlockPos;
// import net.minecraft.core.Direction;
// import net.minecraft.world.entity.player.Player;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.level.Level;
// import net.minecraftforge.api.distmarker.Dist;
//
// public class WandManager implements WandTriggerManager {
//
//   private Table<Integer, Dist, Long> cooldownTable = HashBasedTable.create();
//
//   @Override
//   public boolean perform(Level level, ItemStack stack, Player player, BlockPos pos, Direction side,
//       int eventId) {
//     return false;
//   }
// }
