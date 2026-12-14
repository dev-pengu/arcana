// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.wand;
//
// import io.pengudev.arcana.api.essence.EssenceStack;
// import net.minecraft.core.BlockPos;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.InteractionResult;
// import net.minecraft.world.entity.player.Player;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.item.context.UseOnContext;
// import net.minecraft.world.item.enchantment.Enchantment;
// import net.minecraft.world.level.Level;
//
// import java.util.List;
//
// public interface WandAdornment {
//     int getColor();
//
//     ResourceLocation getFocusDepthLayerIcon();
//
//     ResourceLocation getOrnament();
//
//     AnimationType getAnimation();
//
//     List<EssenceStack> getArcanaCost();
//
//     boolean isCostPerTick();
//
//     InteractionResult onWandClick(ItemStack stack, UseOnContext context);
//
//     void onUsingTick(ItemStack stack, Player player, int v);
//
//     // TODO what is the last arg?
//     void onStoppedUsing(ItemStack stack, Level level, Player player, int v);
//
//     boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player);
//
//     boolean acceptsEnchant(Enchantment enchantment);
//
//     enum AnimationType {
//         WAVE,
//         CHARGE
//     }
// }
