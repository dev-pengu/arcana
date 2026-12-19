package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Persistable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The items one player has crafted, by id, for {@link CraftProgress}, in the order they first
 * crafted them. Items that aren't installed any more are kept, so they count again if the mod
 * returns.
 */
public final class PlayerCrafts implements Persistable {

    private final Set<ResourceLocation> crafted = new LinkedHashSet<>();

    public boolean has(ResourceLocation item) {
        return crafted.contains(item);
    }

    public Set<ResourceLocation> all() {
        return Collections.unmodifiableSet(crafted);
    }

    public boolean isEmpty() {
        return crafted.isEmpty();
    }

    public boolean add(ResourceLocation item) {
        return crafted.add(item);
    }

    public boolean remove(ResourceLocation item) {
        return crafted.remove(item);
    }

    public int clear() {
        int size = crafted.size();
        crafted.clear();
        return size;
    }

    public void set(Collection<ResourceLocation> items) {
        crafted.clear();
        crafted.addAll(items);
    }

    @Override
    public void load(CompoundTag nbt) {
        crafted.clear();
        for (Tag tag : nbt.getList("crafted", Tag.TAG_STRING)) {
            ResourceLocation item = ResourceLocation.tryParse(tag.getAsString());
            if (item != null) {
                crafted.add(item);
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        if (crafted.isEmpty()) {
            return;
        }
        ListTag list = new ListTag();
        crafted.forEach(item -> list.add(StringTag.valueOf(item.toString())));
        nbt.put("crafted", list);
    }

    public static void write(FriendlyByteBuf buf, Collection<ResourceLocation> items) {
        buf.writeCollection(items, FriendlyByteBuf::writeResourceLocation);
    }

    public static Set<ResourceLocation> read(FriendlyByteBuf buf) {
        return buf.readCollection(LinkedHashSet::new, FriendlyByteBuf::readResourceLocation);
    }
}
