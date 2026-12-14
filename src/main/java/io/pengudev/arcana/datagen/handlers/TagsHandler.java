package io.pengudev.arcana.datagen.handlers;

import com.tterrag.registrate.providers.RegistrateTagsProvider;
import io.pengudev.arcana.common.tags.BlockTagLoader;
import io.pengudev.arcana.common.tags.ItemTagLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class TagsHandler {

  public static void initItem(RegistrateTagsProvider<Item> provider) {
    ItemTagLoader.init(provider);
  }

  public static void initBlock(RegistrateTagsProvider<Block> provider) {
    BlockTagLoader.init(provider);
  }
}
