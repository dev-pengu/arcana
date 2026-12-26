package io.pengudev.arcana.integration.jade;

import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.block.TablePart;
import io.pengudev.arcana.integration.probe.BlockProbe;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElementHelper;

public enum TableContentsProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {

    INSTANCE;

    private static final String LINES = "arcana_lines";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        data.put(LINES, BlockProbe.save(BlockProbe.lines(accessor.getLevel(), accessor.getPosition(),
                accessor.getSide(), accessor.getHitResult().getLocation())));
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        IElementHelper elements = IElementHelper.get();
        for (BlockProbe.Line line : BlockProbe.load(accessor.getServerData().getList(LINES, Tag.TAG_COMPOUND))) {
            if (line.hasItem()) {
                tooltip.add(elements.smallItem(line.item()));
                tooltip.append(elements.text(line.text()));
            } else {
                tooltip.add(line.text());
            }
        }
    }

    @Override
    public ResourceLocation getUid() {
        return JadeConfig.TABLE_CONTENTS;
    }

    static @Nullable Accessor<?> towardsMainHalf(IWailaClientRegistration registration,
                                                 @Nullable Accessor<?> accessor) {
        if (!(accessor instanceof BlockAccessor block) ||
                !(block.getBlock() instanceof ResearchTableBlock) ||
                block.getBlockState().getValue(ResearchTableBlock.PART) != TablePart.SIDE) {
            return accessor;
        }
        Level level = block.getLevel();
        BlockPos main = ResearchTableBlock.mainHalf(block.getPosition(), block.getBlockState());
        BlockState mainState = level.getBlockState(main);
        if (!(mainState.getBlock() instanceof ResearchTableBlock)) {
            return accessor;
        }
        BlockHitResult hit = block.getHitResult();
        return registration.blockAccessor()
                .from(block)
                .blockState(mainState)
                .blockEntity(() -> level.getBlockEntity(main))
                .hit(new BlockHitResult(hit.getLocation(), hit.getDirection(), main, hit.isInside()))
                .build();
    }
}
