package io.pengudev.arcana.common.block;

import com.tterrag.registrate.util.entry.BlockEntry;
import io.pengudev.arcana.common.block.property.ArcanaBlockStateProperties;
import java.util.function.Supplier;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import org.jetbrains.annotations.Nullable;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ArcanaLogBlock extends RotatedPillarBlock {

  public static final BooleanProperty NATURAL = ArcanaBlockStateProperties.NATURAL;
  private final Supplier<BlockEntry<RotatedPillarBlock>> strippedBlockSupplier;

  public ArcanaLogBlock(Properties properties, Supplier<BlockEntry<RotatedPillarBlock>> strippedBlockSupplier) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(NATURAL, false));
    this.strippedBlockSupplier = strippedBlockSupplier;
  }

  @Override
  protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(NATURAL);
  }

  public boolean isNatural(BlockState state) {
    return state.getOptionalValue(NATURAL).orElse(false);
  }

  public BlockState changeNatural(BlockState state, boolean natural) {
    if (state.is(this)) {
      return state.setValue(NATURAL, natural);
    }
    return state;
  }

  @Override
  public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context,
      ToolAction toolAction, boolean simulate) {
    if (toolAction == ToolActions.AXE_STRIP) {
      return strippedBlockSupplier.get().getDefaultState().setValue(RotatedPillarBlock.AXIS,
          state.getValue(RotatedPillarBlock.AXIS));
    }
      return super.getToolModifiedState(state, context, toolAction, simulate);
  }
}
