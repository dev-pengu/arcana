package io.pengudev.arcana.common.alchemy;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import lombok.Getter;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaTank {

    @Getter
    private final int capacity;
    @Getter
    private Aspect aspect = Aspect.EMPTY;
    @Getter
    private int amount;

    public EssentiaTank(int capacity) {
        this.capacity = capacity;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public int room(Aspect aspect) {
        return isEmpty() || this.aspect == aspect ? capacity - amount : 0;
    }

    public int add(Aspect aspect, int amount) {
        int added = Math.min(amount, room(aspect));
        if (added > 0) {
            this.aspect = aspect;
            this.amount += added;
        }
        return added;
    }

    public int take(int amount) {
        int taken = Math.min(amount, this.amount);
        this.amount -= taken;
        if (this.amount <= 0) {
            clear();
        }
        return taken;
    }

    public void clear() {
        aspect = Aspect.EMPTY;
        amount = 0;
    }

    public void set(Aspect aspect, int amount) {
        int set = Math.max(0, Math.min(amount, capacity));
        if (set == 0 || aspect == Aspect.EMPTY) {
            clear();
        } else {
            this.aspect = aspect;
            this.amount = set;
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ResourceLocation id = aspect.id();
        if (!isEmpty() && id != null) {
            tag.putString("Aspect", id.toString());
            tag.putInt("Amount", amount);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        ResourceLocation id = tag.contains("Aspect", Tag.TAG_STRING) ?
                ResourceLocation.tryParse(tag.getString("Aspect")) : null;
        Aspect read = id == null ? null : ArcanaAPI.get().aspect().get(id);
        set(read == null ? Aspect.EMPTY : read, tag.getInt("Amount"));
    }
}
