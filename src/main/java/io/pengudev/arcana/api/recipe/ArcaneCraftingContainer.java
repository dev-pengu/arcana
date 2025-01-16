package io.pengudev.arcana.api.recipe;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;

public interface ArcaneCraftingContainer extends CraftingContainer {

  Player getPlayer();
}
