package io.pengudev.arcana.datagen.recipe;

import io.pengudev.arcana.common.recipe.CustomTags;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.Tags.Items;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@AllArgsConstructor
@Getter
@Builder
public final class WoodTypeEntry {

  @NotNull
  private final String modId;
  @NotNull
  private final String woodName;
  @Nullable
  private TagKey<Item> logTag;
  @Nullable
  private final Item log;
  @Nullable
  private final Item strippedLog;
  @Nullable
  private final Item wood;
  @Nullable
  private final Item strippedWood;
  @NotNull
  private final Item planks;
  @Nullable
  private final Item stick;
  @Nullable
  private final Item door;
  @Nullable
  private final Item trapdoor;
  @Nullable
  private final Item slab;
  @Nullable
  private final Item fence;
  @Nullable
  private final Item fenceGate;
  @Nullable
  private final Item stairs;
  @Nullable
  private final Item boat;
  @Nullable
  private final Item chestBoat;
  @Nullable
  private final Item sign;
  @Nullable
  private final Item hangingSign;
  @Nullable
  private final Item button;
  @Nullable
  private final Item pressurePlate;

  private TagKey<Item> stickTag;

  public Item[] getLogs() {
    return new Item[] { this.log, this.wood, this.strippedLog, this.strippedWood };
  }

  public TagKey<Item> getLogTag() {
    if (logTag == null)
      logTag = CustomTags.optionalTag(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(modId, woodName + "_logs"));
    return logTag;
  }

  public TagKey<Item> getStickTag() {
    if (this.stick == null) {
      return Items.RODS_WOODEN;
    } else {
      if (stickTag == null) {
        stickTag = CustomTags.createItemTag("rod/" + BuiltInRegistries.ITEM.getKey(stick).getPath());
      }
      return stickTag;
    }
  }
}
