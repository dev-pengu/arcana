package io.pengudev.arcana.common.block;

import com.tterrag.registrate.util.entry.BlockEntry;
import java.util.function.Supplier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import org.jetbrains.annotations.Nullable;

public class ArcanaWoodBlock extends RotatedPillarBlock {

  private final Supplier<BlockEntry<RotatedPillarBlock>> strippedWoodSupplier;

  public ArcanaWoodBlock(Properties properties, Supplier<BlockEntry<RotatedPillarBlock>> strippedWoodSupplier) {
    super(properties);
    this.strippedWoodSupplier = strippedWoodSupplier;
  }

  @Override
  public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context,
      ToolAction toolAction, boolean simulate) {
    if (toolAction == ToolActions.AXE_STRIP) {
      return strippedWoodSupplier.get().getDefaultState().setValue(RotatedPillarBlock.AXIS,
          state.getValue(RotatedPillarBlock.AXIS));
    }
      return super.getToolModifiedState(state, context, toolAction, simulate);
  }
}
