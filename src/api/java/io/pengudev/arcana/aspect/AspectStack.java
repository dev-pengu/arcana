package io.pengudev.arcana.aspect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.pengudev.arcana.ArcanaAPI;
import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class AspectStack {

  private static final String TAG_ASPECT = "arcana:aspect";
  private static final String TAG_AMOUNT = "arcana:amount";

  public static final AspectStack EMPTY = new AspectStack(Aspect.EMPTY, 0);

  public static final Codec<AspectStack> CODEC = RecordCodecBuilder.create(
      instance -> instance.group(
          Aspect.CODEC.fieldOf("aspect").forGetter(AspectStack::getAspect),
          Codec.FLOAT.fieldOf("amount").forGetter(AspectStack::getAmount)
      ).apply(instance, AspectStack::new)
  );

  @Getter
  private boolean isEmpty;
  private float amount;
  private final Aspect aspect;

  public AspectStack(Aspect aspect, float amount) {
    if (aspect == null) {
      throw new IllegalArgumentException("Cannot create an AspectStack from a null aspect");
    } else if (ArcanaAPI.get().aspect().getKey(aspect) == null) {
      throw new IllegalArgumentException("Cannot create an AspectStack from an unregistered aspect");
    }
    this.aspect = aspect;
    this.amount = amount;

    updateEmpty();
  }

  public AspectStack(AspectStack stack, float amount) {
    this(stack.aspect, amount);
  }

  public final Aspect getAspect() {
    return isEmpty ? Aspect.EMPTY : aspect;
  }

  public final Aspect getRawAspect() {
    return aspect;
  }

  protected void updateEmpty() {
    isEmpty = getRawAspect() == Aspect.EMPTY || this.amount <= 0;
  }

  public float getAmount() {
    return isEmpty ? 0 : amount;
  }

  public void setAmount(float amount) {
    if (getRawAspect() == Aspect.EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
    this.amount = amount;
    updateEmpty();
  }

  public void grow(float amount) {
    setAmount(this.amount + amount);
  }

  public void shrink(float amount) {
    setAmount(this.amount - amount);
  }

  public Component getDisplayName() {
    return this.getAspect().getDescription();
  }

  public String getTranslationKey() {
    return this.getAspect().getDescriptionId();
  }

  public AspectStack copy() { return new AspectStack(getAspect(), amount); }

  public boolean isAspectEqual(@NotNull AspectStack other) {
    return getAspect() == other.getAspect();
  }

  public boolean containsAspect(@NotNull AspectStack other) {
    return isAspectEqual(other) && amount >= other.amount;
  }

  public boolean isAspectStackIdentical(AspectStack other) {
    return isAspectEqual(other) && amount == other.amount;
  }

  @Override
  public int hashCode() {
    int code = 1;
    code = 31 * code + getAspect().hashCode();
    return code;
  }

  @Override
  public boolean equals(Object obj) {
    if (!(obj instanceof AspectStack stack)) {
      return false;
    }
    return isAspectEqual(stack);
  }


  public static AspectStack loadFromNbt(CompoundTag nbt) {
    if (nbt == null) {
      return EMPTY;
    }
    if (!nbt.contains(TAG_ASPECT, Tag.TAG_STRING)) {
      return EMPTY;
    }
    ResourceLocation aspectId = ResourceLocation.tryParse(nbt.getString(TAG_ASPECT));
    Aspect aspect = ArcanaAPI.get().aspect().get(aspectId);
    if (aspect == null) {
      return EMPTY;
    }
    float amount = nbt.getFloat(TAG_AMOUNT);
    return new AspectStack(aspect, amount);
  }

  public void writeToNbt(CompoundTag nbt) {
    nbt.putString(TAG_ASPECT, aspect.id().toString());
    nbt.putFloat(TAG_AMOUNT, amount);
  }

  public void writeToPacket(FriendlyByteBuf buf) {
    buf.writeResourceLocation(aspect.id());
    buf.writeFloat(amount);
  }

  public static AspectStack readFromPacket(FriendlyByteBuf buf) {
    ResourceLocation aspectId = buf.readResourceLocation();
    Aspect aspect = ArcanaAPI.get().aspect().get(aspectId);
    if (aspect == Aspect.EMPTY)
      return EMPTY;
    float amount = buf.readFloat();
    return new AspectStack(aspect, amount);
  }
}
