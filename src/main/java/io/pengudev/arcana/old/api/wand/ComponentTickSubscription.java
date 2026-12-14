package io.pengudev.arcana.old.api.wand;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@FunctionalInterface
public interface ComponentTickSubscription {
    void onTick(ItemStack stack, Player player);
}
