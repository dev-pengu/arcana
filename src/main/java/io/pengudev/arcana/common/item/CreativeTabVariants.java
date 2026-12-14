package io.pengudev.arcana.common.item;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

/**
 * Implemented by items and blocks that show several variants in the creative tab instead of just their default
 * stack.
 */
public interface CreativeTabVariants {

  List<ItemStack> creativeTabStacks();

  /** The variants, for ones that depend on the world's registries, like loot disks from datapacks. */
  default List<ItemStack> creativeTabStacks(HolderLookup.Provider holders) {
    return creativeTabStacks();
  }
}
