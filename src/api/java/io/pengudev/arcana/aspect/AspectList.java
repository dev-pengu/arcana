package io.pengudev.arcana.aspect;

import io.pengudev.arcana.ArcanaAPI;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An immutable set of aspects with amounts, such as the aspects an item is made of.
 *
 * <p>
 * Each aspect appears at most once: building a list from stacks that repeat an aspect adds their
 * amounts together. Aspects with an amount of zero or less are left out. Aspects keep the order in
 * which they were first added.
 *
 * <p>
 * Every method that looks like it changes the list returns a new list instead.
 */
public final class AspectList implements Iterable<AspectStack> {

    /** The list with no aspects. */
    public static final AspectList EMPTY = new AspectList(Map.of());

    /** One entry in {@link #CODEC}. Unlike {@link AspectStack#CODEC}, an unknown aspect is an error. */
    private static final Codec<Map.Entry<Aspect, Float>> ENTRY_CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Aspect.CODEC.fieldOf("aspect").forGetter(Map.Entry::getKey),
                    Codec.FLOAT.fieldOf("amount").forGetter(Map.Entry::getValue)).apply(instance, Map::entry));

    /**
     * Serializes a list as an array of {@code {"aspect": "arcana:fire", "amount": 4}} objects.
     * Decoding fails if an aspect id is not registered.
     */
    public static final Codec<AspectList> CODEC = ENTRY_CODEC.listOf().xmap(
            entries -> {
                Map<Aspect, Float> amounts = new LinkedHashMap<>();
                entries.forEach(entry -> amounts.merge(entry.getKey(), entry.getValue(), Float::sum));
                return of(amounts);
            },
            list -> List.copyOf(list.amounts.entrySet()));

    private final Map<Aspect, Float> amounts;

    private AspectList(Map<Aspect, Float> amounts) {
        this.amounts = amounts;
    }

    /** Creates a list from the given stacks, adding together the amounts of repeated aspects. */
    public static AspectList of(AspectStack... stacks) {
        return of(List.of(stacks));
    }

    /** Creates a list from the given stacks, adding together the amounts of repeated aspects. */
    public static AspectList of(Collection<AspectStack> stacks) {
        Map<Aspect, Float> amounts = new LinkedHashMap<>();
        for (AspectStack stack : stacks) {
            amounts.merge(stack.getAspect(), stack.getAmount(), Float::sum);
        }
        return of(amounts);
    }

    /** Creates a list from aspect amounts, leaving out the empty aspect and amounts of zero or less. */
    private static AspectList of(Map<Aspect, Float> amounts) {
        Map<Aspect, Float> kept = new LinkedHashMap<>();
        amounts.forEach((aspect, amount) -> {
            if (aspect != Aspect.EMPTY && amount > 0) {
                kept.put(aspect, amount);
            }
        });
        return kept.isEmpty() ? EMPTY : new AspectList(Collections.unmodifiableMap(kept));
    }

    /**
     * Returns how much of an aspect the list has.
     *
     * @return the amount, or {@code 0} if the list doesn't have the aspect
     */
    public float get(Aspect aspect) {
        return amounts.getOrDefault(aspect, 0f);
    }

    /** Returns whether the list has some of the given aspect. */
    public boolean contains(Aspect aspect) {
        return amounts.containsKey(aspect);
    }

    /** Returns whether the list has no aspects. */
    public boolean isEmpty() {
        return amounts.isEmpty();
    }

    /** Returns how many different aspects the list has. */
    public int size() {
        return amounts.size();
    }

    /** Returns the amounts of all the aspects added together. */
    public float total() {
        float total = 0;
        for (float amount : amounts.values()) {
            total += amount;
        }
        return total;
    }

    /**
     * Returns the list as stacks. The stacks are new copies, so changing them doesn't change this
     * list.
     */
    public List<AspectStack> stacks() {
        List<AspectStack> stacks = new ArrayList<>(amounts.size());
        amounts.forEach((aspect, amount) -> stacks.add(new AspectStack(aspect, amount)));
        return stacks;
    }

    /** Iterates over copies of the list's stacks; see {@link #stacks()}. */
    @Override
    public @NotNull Iterator<AspectStack> iterator() {
        return stacks().iterator();
    }

    /** Returns a list with the amounts of both lists added together. */
    public AspectList add(AspectList other) {
        if (other.isEmpty()) {
            return this;
        }
        Map<Aspect, Float> result = new LinkedHashMap<>(amounts);
        other.amounts.forEach((aspect, amount) -> result.merge(aspect, amount, Float::sum));
        return of(result);
    }

    /**
     * Returns a list with the amounts of {@code other} taken away. Aspects that drop to zero or less
     * are removed.
     */
    public AspectList subtract(AspectList other) {
        if (other.isEmpty()) {
            return this;
        }
        Map<Aspect, Float> result = new LinkedHashMap<>(amounts);
        other.amounts.forEach((aspect, amount) -> result.computeIfPresent(aspect, (a, old) -> old - amount));
        return of(result);
    }

    /** Returns a list with every amount multiplied by {@code factor}. */
    public AspectList multiply(float factor) {
        Map<Aspect, Float> result = new LinkedHashMap<>();
        amounts.forEach((aspect, amount) -> result.put(aspect, amount * factor));
        return of(result);
    }

    /**
     * Returns a list with every amount rounded down to a whole number. Aspects that round down to
     * zero are removed, except that if every aspect would be removed, the largest one is kept with an
     * amount of 1, so a non-empty list never becomes empty.
     */
    public AspectList floor() {
        Map<Aspect, Float> result = new LinkedHashMap<>();
        Aspect largest = null;
        for (Map.Entry<Aspect, Float> entry : amounts.entrySet()) {
            result.put(entry.getKey(), (float) Math.floor(entry.getValue()));
            if (largest == null || entry.getValue() > amounts.get(largest)) {
                largest = entry.getKey();
            }
        }
        AspectList floored = of(result);
        return floored.isEmpty() && largest != null ? of(Map.of(largest, 1f)) : floored;
    }

    /** Writes the list to a network buffer, to be read by {@link #read(FriendlyByteBuf)}. */
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(amounts.size());
        amounts.forEach((aspect, amount) -> {
            buf.writeResourceLocation(aspect.id());
            buf.writeFloat(amount);
        });
    }

    /**
     * Reads a list written by {@link #write(FriendlyByteBuf)}. Aspects this side doesn't know are
     * skipped.
     */
    public static AspectList read(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<Aspect, Float> amounts = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            ResourceLocation id = buf.readResourceLocation();
            float amount = buf.readFloat();
            Aspect aspect = ArcanaAPI.get().aspect().get(id);
            if (aspect != null) {
                amounts.merge(aspect, amount, Float::sum);
            }
        }
        return of(amounts);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AspectList other && amounts.equals(other.amounts);
    }

    @Override
    public int hashCode() {
        return amounts.hashCode();
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder("AspectList[");
        amounts.forEach((aspect, amount) -> builder.append(aspect.id()).append('=').append(amount).append(", "));
        if (!amounts.isEmpty()) {
            builder.setLength(builder.length() - 2);
        }
        return builder.append(']').toString();
    }
}
