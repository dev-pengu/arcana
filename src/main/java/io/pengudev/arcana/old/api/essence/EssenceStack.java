// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence;
//
//
// import com.mojang.serialization.Codec;
// import com.mojang.serialization.codecs.RecordCodecBuilder;
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import lombok.Setter;
// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.nbt.Tag;
// import net.minecraft.network.FriendlyByteBuf;
// import net.minecraft.network.chat.Component;
// import org.jetbrains.annotations.NotNull;
//
// import java.util.Objects;
//
// public class EssenceStack {
//
//   public static final EssenceStack EMPTY = new EssenceStack(Essence.EMPTY, 0);
//   public static final Codec<EssenceStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
//           ArcanaRegistries.ESSENCE.codec().fieldOf("EssenceName").forGetter(EssenceStack::getEssence),
//           Codec.INT.fieldOf("Amount").forGetter(EssenceStack::getAmount))
//           .apply(instance, (essence, amount) -> {
//             EssenceStack stack = new EssenceStack(essence, amount);
//             Objects.requireNonNull(stack);
//             return stack;
//           }));
//
//   @Setter
//   private int amount;
//   private final Essence essence;
//
//   public EssenceStack(Essence essence, int amount) {
//     this.essence = essence;
//     this.amount = amount;
//   }
//
//   public EssenceStack(EssenceStack essenceStack, int amount) {
//     this(essenceStack.essence, amount);
//   }
//
//   public EssenceStack(Essence essence) {
//     this(essence, 1);
//   }
//
//   public boolean isEmpty() {
//     return this == EMPTY || this.essence == null || this.amount <= 0;
//   }
//
//   /**
//    * Splits off a stack of the given amount of this stack and reduces this stack by the amount.
//    */
//   public EssenceStack split(int amount) {
//     int i = Math.min(amount, this.amount);
//     EssenceStack essenceStack = this.copyWithAmount(i);
//     this.shrink(i);
//     return essenceStack;
//   }
//
//   /**
//    * Creates a copy of this stack with {@code 0} amount.
//    */
//   public EssenceStack copyAndClear() {
//     if (this.isEmpty()) {
//       return EMPTY;
//     } else {
//       EssenceStack essenceStack = this.copy();
//       this.setAmount(0);
//       return essenceStack;
//     }
//   }
//
//   public Essence getEssence() {
//     return this.isEmpty() ? Essence.EMPTY : this.essence;
//   }
//
//   public int getAmount() {
//     return this.isEmpty() ? 0 : this.amount;
//   }
//
//   public Component getDisplayName() { return this.getEssence().getDescription(this); }
//
//   public String getTranslationKey() { return this.getEssence().getDescriptionId(this); }
//
//   boolean is(Essence essence) {
//     return this.essence == essence;
//   }
//
//   public EssenceStack copy() {
//     if (isEmpty()) {
//       return EMPTY;
//     }
//     return new EssenceStack(this.essence, this.amount);
//   }
//
//   public EssenceStack copyWithAmount(int amount) {
//     if (isEmpty()) {
//       return EMPTY;
//     }
//     return new EssenceStack(this.essence, amount);
//   }
//
//   /**
//    * Limits the amount of this stack is at most the given amount.
//    */
//   public void limitSize(int amount) {
//     if (!this.isEmpty() && this.getAmount() > amount) {
//       this.setAmount(amount);
//     }
//   }
//
//   /**
//    * Adds the given amount to this stack.
//    */
//   public void grow(int addedAmount) {
//     this.setAmount(this.getAmount() + addedAmount);
//   }
//
//   /**
//    * Removes the given amount from this stack.
//    */
//   public void shrink(int removedAmount) {
//     this.grow(-removedAmount);
//   }
//
//   @Override
//   public String toString() {
//     return this.getAmount() + " " + this.getEssence();
//   }
//
//   public boolean isEssenceStackIdentical(EssenceStack other) { return isEssenceEqual(other) && this.amount == other.amount; }
//
//   public boolean isEssenceEqual(@NotNull EssenceStack other) {
//     return this.is(other.essence);
//   }
//
//   @Override
//   public final int hashCode()
//   {
//     int code = 1;
//     code = 31*code + getEssence().hashCode();
//     return code;
//   }
//
//   @Override
//   public final boolean equals(Object o)
//   {
//     if (!(o instanceof EssenceStack))
//     {
//       return false;
//     }
//     return isEssenceEqual((EssenceStack) o);
//   }
//
//   public static boolean matches(EssenceStack first, EssenceStack second) {
//     if (first == second) {
//       return true;
//     }
//     return first.getAmount() == second.getAmount() && first.getEssence() == second.getEssence();
//   }
//
//   public static boolean isSameEssence(EssenceStack first, EssenceStack second) {
//     return first.is(second.getEssence());
//   }
//
//   public static EssenceStack loadEssenceStackFromNBT(CompoundTag nbt) {
//     if (nbt == null) {
//       return null;
//     }
//     if (!nbt.contains("EssenceName", Tag.TAG_STRING)) {
//       return null;
//     }
//
//     String essenceName = nbt.getString("EssenceName");
//     Essence e = ArcanaRegistries.ESSENCE.getOrDefault(essenceName, Essence.EMPTY);
//     if (e == null) {
//       return null;
//     }
//     return new EssenceStack(e, nbt.getInt("Amount"));
//   }
//
//   public CompoundTag writeToNBT(CompoundTag nbt) {
//     nbt.putString("EssenceName", ArcanaRegistries.ESSENCE.getKey(getEssence()));
//     nbt.putInt("Amount", amount);
//
//     return nbt;
//   }
//
//   public void writeToPacket(FriendlyByteBuf buf) {
//     buf.writeUtf(ArcanaRegistries.ESSENCE.getKey(getEssence()));
//     buf.writeVarInt(getAmount());
//   }
//
//   public static EssenceStack readFromPacket(FriendlyByteBuf buf) {
//     Essence essence = ArcanaRegistries.ESSENCE.getOrDefault(buf.readUtf(), Essence.EMPTY);
//     int amount = buf.readVarInt();
//     if (essence == Essence.EMPTY) return EMPTY;
//     return new EssenceStack(essence, amount);
//   }
// }
