// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence;
//
// import io.pengudev.arcana.api.essence.capability.EssenceHandler;
// import net.minecraft.nbt.CompoundTag;
// import org.jetbrains.annotations.NotNull;
// import org.jetbrains.annotations.Nullable;
//
// import java.util.function.Predicate;
//
// public class EssenceContainerImpl implements EssenceHandler, EssenceContainer {
//
//     protected Predicate<EssenceStack> validator;
//     @NotNull
//     protected EssenceStack essence = EssenceStack.EMPTY;
//     protected int capacity;
//
//     public EssenceContainerImpl(int capacity) { this(capacity, e -> true); }
//
//     public EssenceContainerImpl(int capacity, Predicate<EssenceStack> validator) {
//         this.capacity = capacity;
//         this.validator = validator;
//     }
//
//     public EssenceContainerImpl setCapacity(int capacity) {
//         this.capacity = capacity;
//         return this;
//     }
//
//     public EssenceContainerImpl setValidator(Predicate<EssenceStack> validator) {
//         if (validator != null) {
//             this.validator = validator;
//         }
//         return this;
//     }
//
//     @Override
//     public boolean isEssenceValid(EssenceStack stack) {
//         return validator.test(stack);
//     }
//
//     @Override
//     public int getCapacity() {
//         return capacity;
//     }
//
//     @Override
//     public @NotNull EssenceStack getEssence() {
//         return essence;
//     }
//
//     @Override
//     public int getEssenceAmount() {
//         return essence.getAmount();
//     }
//
//     public EssenceContainerImpl readFromNBT(CompoundTag nbt) {
//         EssenceStack essence = EssenceStack.loadEssenceStackFromNBT(nbt);
//         setEssence(essence);
//         return this;
//     }
//
//     public CompoundTag writeToNBT(CompoundTag nbt) {
//         essence.writeToNBT(nbt);
//         return nbt;
//     }
//
//     @Override
//     public int getContainers() {
//         return 1;
//     }
//
//     @Override
//     public @Nullable EssenceStack getEssenceInTank(int containerIndex) {
//         return getEssence();
//     }
//
//     @Override
//     public int getContainerCapacity(int containerIndex) {
//         return getCapacity();
//     }
//
//     @Override
//     public boolean isEssenceValid(int containerIndex, @NotNull EssenceStack stack) {
//         return isEssenceValid(stack);
//     }
//
//     @Override
//     public int fill(EssenceStack resource, EssenceAction action) {
//         if (resource.isEmpty() || !isEssenceValid(resource)) {
//             return 0;
//         }
//         if (action.simulate()) {
//             if (essence.isEmpty()) {
//                 return Math.min(capacity, resource.getAmount());
//             }
//             if (!essence.isEssenceEqual(resource)) {
//                 return 0;
//             }
//             return Math.min(capacity - essence.getAmount(), resource.getAmount());
//         }
//         if (essence.isEmpty()) {
//             essence = new EssenceStack(resource, Math.min(capacity, resource.getAmount()));
//             onContentsChanged();
//             return essence.getAmount();
//         }
//         if (!essence.isEssenceEqual(resource)) {
//             return 0;
//         }
//         int filled = capacity - essence.getAmount();
//         if (resource.getAmount() < filled) {
//             essence.grow(resource.getAmount());
//             filled = resource.getAmount();
//         } else {
//             essence.setAmount(capacity);
//         }
//         if (filled > 0) {
//             onContentsChanged();
//         }
//         return filled;
//     }
//
//     @Override
//     public @NotNull EssenceStack drain(EssenceStack resource, EssenceAction action) {
//         if (resource.isEmpty() || !resource.isEssenceEqual(essence)) {
//             return EssenceStack.EMPTY;
//         }
//         return drain(resource.getAmount(), action);
//     }
//
//     @Override
//     public @NotNull EssenceStack drain(int maxDrain, EssenceAction action) {
//         int drained = maxDrain;
//         if (essence.getAmount() < drained) {
//             drained = essence.getAmount();
//         }
//         EssenceStack stack = new EssenceStack(essence, drained);
//         if (action.execute() && drained > 0) {
//             essence.shrink(drained);
//             onContentsChanged();
//         }
//         return stack;
//     }
//
//     protected void onContentsChanged() {
//
//     }
//
//     public void setEssence(EssenceStack stack) { this.essence = stack; }
//
//     public boolean isEmpty() { return essence.isEmpty(); }
//
//     public int getSpaceAvailable() { return Math.max(0, capacity - essence.getAmount()); }
// }
