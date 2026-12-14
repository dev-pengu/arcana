package io.pengudev.arcana.old.api;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface RepairableItem {
    boolean doRepair(ItemStack stack, Player player, int amount);
}
