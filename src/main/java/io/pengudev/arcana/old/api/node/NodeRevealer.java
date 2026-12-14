package io.pengudev.arcana.old.api.node;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface NodeRevealer {
    boolean showNodes(ItemStack stack, LivingEntity entity);
}
