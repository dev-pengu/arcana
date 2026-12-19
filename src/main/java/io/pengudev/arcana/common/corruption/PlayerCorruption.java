package io.pengudev.arcana.common.corruption;

import io.pengudev.arcana.Persistable;
import io.pengudev.arcana.corruption.CorruptionType;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Arrays;

/** One player's corruption, an amount of each kind, none below 0. */
public final class PlayerCorruption implements Persistable {

    private static final String TAG = "corruption";

    private final int[] amounts = new int[CorruptionType.values().length];

    public int get(CorruptionType type) {
        return amounts[type.ordinal()];
    }

    public void set(CorruptionType type, int amount) {
        amounts[type.ordinal()] = Math.max(0, amount);
    }

    public int total() {
        long total = 0;
        for (int amount : amounts) {
            total += amount;
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public boolean isEmpty() {
        return total() == 0;
    }

    public void clear() {
        Arrays.fill(amounts, 0);
    }

    public void write(FriendlyByteBuf buf) {
        for (int amount : amounts) {
            buf.writeVarInt(amount);
        }
    }

    public static PlayerCorruption read(FriendlyByteBuf buf) {
        PlayerCorruption corruption = new PlayerCorruption();
        for (CorruptionType type : CorruptionType.values()) {
            corruption.set(type, buf.readVarInt());
        }
        return corruption;
    }

    public PlayerCorruption copy() {
        PlayerCorruption copy = new PlayerCorruption();
        System.arraycopy(amounts, 0, copy.amounts, 0, amounts.length);
        return copy;
    }

    @Override
    public void load(CompoundTag nbt) {
        CompoundTag tag = nbt.getCompound(TAG);
        for (CorruptionType type : CorruptionType.values()) {
            set(type, tag.getInt(type.serializedName()));
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        if (isEmpty()) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        for (CorruptionType type : CorruptionType.values()) {
            if (get(type) > 0) {
                tag.putInt(type.serializedName(), get(type));
            }
        }
        nbt.put(TAG, tag);
    }
}
