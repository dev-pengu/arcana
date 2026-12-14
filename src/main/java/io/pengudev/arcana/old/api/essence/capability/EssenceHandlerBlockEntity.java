// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence.capability;
//
// import io.pengudev.arcana.api.essence.EssenceContainerImpl;
// import io.pengudev.arcana.common.capabilities.ArcanaCapabilities;
// import net.minecraft.core.BlockPos;
// import net.minecraft.core.Direction;
// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.world.level.block.entity.BlockEntity;
// import net.minecraft.world.level.block.entity.BlockEntityType;
// import net.minecraft.world.level.block.state.BlockState;
// import net.minecraftforge.common.capabilities.Capability;
// import net.minecraftforge.common.util.LazyOptional;
// import org.jetbrains.annotations.NotNull;
// import org.jetbrains.annotations.Nullable;
//
// public class EssenceHandlerBlockEntity extends BlockEntity {
//     protected EssenceContainerImpl essenceContainer = new EssenceContainerImpl(64);
//
//     private final LazyOptional<EssenceHandler> holder = LazyOptional.of(() -> essenceContainer);
//
//     public EssenceHandlerBlockEntity(@NotNull BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state) {
//         super(blockEntityType, pos, state);
//     }
//
//     @Override
//     public void load(@NotNull CompoundTag tag) {
//         super.load(tag);
//         essenceContainer.readFromNBT(tag);
//     }
//
//     @Override
//     protected void saveAdditional(@NotNull CompoundTag tag) {
//         super.saveAdditional(tag);
//         essenceContainer.writeToNBT(tag);
//     }
//
//     @Override
//     public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction facing) {
//         if (cap == ArcanaCapabilities.ESSENCE_HANDLER)
//             return holder.cast();
//         return super.getCapability(cap, facing);
//     }
// }
