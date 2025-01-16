package io.pengudev.arcana.api.gear;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface CorruptedArmor {

    int getCorruption(ItemStack stack, Player player);
}
