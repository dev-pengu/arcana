package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.alchemy.AspectFilter;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.alchemy.PipeNetworks;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class FilteredPipeBlockEntity extends EssentiaPipeBlockEntity {

    @Getter
    private ItemStack filterStack = ItemStack.EMPTY;

    protected FilteredPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public @Nullable Aspect getFilter() {
        return AspectFilter.of(filterStack);
    }

    public boolean matchesFilter(Aspect aspect) {
        Aspect filter = getFilter();
        return filter == null || filter == aspect;
    }

    public ItemStack swapFilter(ItemStack stack) {
        ItemStack old = filterStack;
        filterStack = stack.copyWithCount(stack.isEmpty() ? 0 : 1);
        changed(true);
        if (level != null) {
            // Advanced networks route by filter
            PipeNetworks.changed(level);
        }
        return old;
    }

    public void dropFilter() {
        if (level != null && !filterStack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, filterStack);
            filterStack = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!filterStack.isEmpty()) {
            tag.put("Filter", filterStack.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        filterStack = tag.contains("Filter") ? ItemStack.of(tag.getCompound("Filter")) : ItemStack.EMPTY;
    }
}
