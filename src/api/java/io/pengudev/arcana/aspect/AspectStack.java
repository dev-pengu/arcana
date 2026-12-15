package io.pengudev.arcana.aspect;

import io.pengudev.arcana.ArcanaAPI;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * An amount of a single {@link Aspect}, the aspect equivalent of an {@code ItemStack}.
 *
 * <p>
 * A stack is <em>empty</em> when its aspect is {@link Aspect#EMPTY} or its amount is zero or
 * less. An empty stack reports {@link Aspect#EMPTY} as its aspect and {@code 0} as its amount,
 * but keeps its underlying aspect and amount (see {@link #getRawAspect()}).
 *
 * <p>
 * Stacks are mutable. Use {@link #copy()} before changing a stack you don't own.
 */
public class AspectStack {

    private static final String TAG_ASPECT = "arcana:aspect";
    private static final String TAG_AMOUNT = "arcana:amount";

    /** The shared empty stack. It cannot be modified. */
    public static final AspectStack EMPTY = new AspectStack(Aspect.EMPTY, 0);

    /**
     * Serializes a stack as an object with {@code "aspect"} (a registry id) and {@code "amount"}. An
     * empty stack is written without an aspect, and an object without one is read as {@link #EMPTY}.
     */
    public static final Codec<AspectStack> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Aspect.CODEC.optionalFieldOf("aspect")
                            .forGetter(stack -> stack.isEmpty ? Optional.empty() : Optional.of(stack.aspect)),
                    Codec.FLOAT.optionalFieldOf("amount", 0f).forGetter(AspectStack::getAmount))
                    .apply(instance, (aspect, amount) -> aspect.map(a -> new AspectStack(a, amount)).orElse(EMPTY)));

    /** Whether this stack is empty: its aspect is {@link Aspect#EMPTY} or its amount is zero or less. */
    @Getter
    private boolean isEmpty;
    private float amount;
    private final Aspect aspect;

    /**
     * Creates a stack of the given aspect.
     *
     * @param aspect the aspect, which must be registered or be {@link Aspect#EMPTY}
     * @param amount the amount; zero or less makes the stack empty
     * @throws IllegalArgumentException if {@code aspect} is {@code null} or not registered
     */
    public AspectStack(Aspect aspect, float amount) {
        if (aspect == null) {
            throw new IllegalArgumentException("Cannot create an AspectStack from a null aspect");
        } else if (aspect != Aspect.EMPTY && aspect.id() == null) {
            throw new IllegalArgumentException("Cannot create an AspectStack from an unregistered aspect");
        }
        this.aspect = aspect;
        this.amount = amount;

        updateEmpty();
    }

    /**
     * Creates a stack of the same aspect as {@code stack}, with a different amount.
     *
     * @param stack  the stack whose underlying aspect to use
     * @param amount the amount for the new stack
     * @throws IllegalArgumentException if the stack's aspect is not registered
     */
    public AspectStack(AspectStack stack, float amount) {
        this(stack.aspect, amount);
    }

    /**
     * Returns the stack's aspect.
     *
     * @return the aspect, or {@link Aspect#EMPTY} if the stack is empty
     */
    public final Aspect getAspect() {
        return isEmpty ? Aspect.EMPTY : aspect;
    }

    /**
     * Returns the aspect the stack was created with, even if the stack is now empty.
     *
     * @return the underlying aspect
     */
    public final Aspect getRawAspect() {
        return aspect;
    }

    /** Recalculates {@link #isEmpty()}. Called whenever the amount changes. */
    protected void updateEmpty() {
        isEmpty = getRawAspect() == Aspect.EMPTY || this.amount <= 0;
    }

    /**
     * Returns the amount of the aspect in this stack.
     *
     * @return the amount, or {@code 0} if the stack is empty
     */
    public float getAmount() {
        return isEmpty ? 0 : amount;
    }

    /**
     * Sets the amount of the aspect in this stack. Setting it to zero or less makes the stack empty.
     *
     * @param amount the new amount
     * @throws IllegalStateException if the stack's aspect is {@link Aspect#EMPTY}
     */
    public void setAmount(float amount) {
        if (getRawAspect() == Aspect.EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.amount = amount;
        updateEmpty();
    }

    /**
     * Adds to the amount in this stack.
     *
     * @param amount how much to add
     * @throws IllegalStateException if the stack's aspect is {@link Aspect#EMPTY}
     */
    public void grow(float amount) {
        setAmount(this.amount + amount);
    }

    /**
     * Subtracts from the amount in this stack. The stack becomes empty if the result is zero or less.
     *
     * @param amount how much to subtract
     * @throws IllegalStateException if the stack's aspect is {@link Aspect#EMPTY}
     */
    public void shrink(float amount) {
        setAmount(this.amount - amount);
    }

    /**
     * Returns the display name of the stack's aspect.
     *
     * @return the aspect's name, or a blank component if the stack is empty
     */
    public Component getDisplayName() {
        return this.getAspect().getDescription();
    }

    /**
     * Returns the translation key of the stack's aspect.
     *
     * @return the aspect's translation key
     */
    public String getTranslationKey() {
        return this.getAspect().getDescriptionId();
    }

    /**
     * Returns a new stack with the same aspect and amount.
     *
     * @return an independent copy of this stack, or {@link #EMPTY} if this stack is empty
     */
    public AspectStack copy() {
        return isEmpty ? EMPTY : new AspectStack(aspect, amount);
    }

    /**
     * Checks whether two stacks hold the same aspect, ignoring amounts.
     *
     * @param other the stack to compare with
     * @return {@code true} if both stacks report the same aspect
     */
    public boolean isAspectEqual(@NotNull AspectStack other) {
        return getAspect() == other.getAspect();
    }

    /**
     * Checks whether this stack holds at least as much of the same aspect as {@code other}.
     *
     * @param other the stack to compare with
     * @return {@code true} if the aspects match and this stack's amount is at least {@code other}'s
     */
    public boolean containsAspect(@NotNull AspectStack other) {
        return isAspectEqual(other) && getAmount() >= other.getAmount();
    }

    /**
     * Checks whether two stacks hold the same aspect and exactly the same amount.
     *
     * @param other the stack to compare with
     * @return {@code true} if the aspects and amounts both match
     */
    public boolean isAspectStackIdentical(AspectStack other) {
        return isAspectEqual(other) && getAmount() == other.getAmount();
    }

    /** Hashes on the aspect only, to match {@link #equals(Object)}. */
    @Override
    public int hashCode() {
        int code = 1;
        code = 31 * code + getAspect().hashCode();
        return code;
    }

    /**
     * Two stacks are equal if they hold the same aspect, whatever their amounts. Use
     * {@link #isAspectStackIdentical(AspectStack)} to compare amounts too.
     */
    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof AspectStack stack)) {
            return false;
        }
        return isAspectEqual(stack);
    }

    /**
     * Reads a stack written by {@link #writeToNbt(CompoundTag)}.
     *
     * @param nbt the tag to read from; may be {@code null}
     * @return the stack, or {@link #EMPTY} if the tag is {@code null}, has no valid aspect id, or
     *         names an aspect that is not registered
     */
    public static AspectStack loadFromNbt(CompoundTag nbt) {
        if (nbt == null) {
            return EMPTY;
        }
        if (!nbt.contains(TAG_ASPECT, Tag.TAG_STRING)) {
            return EMPTY;
        }
        ResourceLocation aspectId = ResourceLocation.tryParse(nbt.getString(TAG_ASPECT));
        if (aspectId == null) {
            return EMPTY;
        }
        Aspect aspect = ArcanaAPI.get().aspect().get(aspectId);
        if (aspect == null) {
            return EMPTY;
        }
        float amount = nbt.getFloat(TAG_AMOUNT);
        return new AspectStack(aspect, amount);
    }

    /**
     * Writes this stack's aspect id and amount into {@code nbt}. For an empty stack, removes them
     * instead, so {@link #loadFromNbt(CompoundTag)} reads it back as {@link #EMPTY}.
     *
     * @param nbt the tag to write to
     */
    public void writeToNbt(CompoundTag nbt) {
        if (isEmpty) {
            nbt.remove(TAG_ASPECT);
            nbt.remove(TAG_AMOUNT);
            return;
        }
        nbt.putString(TAG_ASPECT, aspect.id().toString());
        nbt.putFloat(TAG_AMOUNT, amount);
    }

    /**
     * Writes this stack to a network buffer: a flag saying whether the stack is empty, then, if it
     * isn't, the aspect id and amount.
     *
     * @param buf the buffer to write to
     * @see #readFromPacket(FriendlyByteBuf)
     */
    public void writeToPacket(FriendlyByteBuf buf) {
        buf.writeBoolean(isEmpty);
        if (isEmpty) {
            return;
        }
        buf.writeResourceLocation(aspect.id());
        buf.writeFloat(amount);
    }

    /**
     * Reads a stack written by {@link #writeToPacket(FriendlyByteBuf)}. Always reads everything that
     * was written, so the rest of the packet stays aligned.
     *
     * @param buf the buffer to read from
     * @return the stack that was written, or {@link #EMPTY} if it was empty or its aspect is not
     *         registered on this side
     */
    public static AspectStack readFromPacket(FriendlyByteBuf buf) {
        if (buf.readBoolean()) {
            return EMPTY;
        }
        ResourceLocation aspectId = buf.readResourceLocation();
        float amount = buf.readFloat();
        Aspect aspect = ArcanaAPI.get().aspect().get(aspectId);
        return aspect == null ? EMPTY : new AspectStack(aspect, amount);
    }
}
