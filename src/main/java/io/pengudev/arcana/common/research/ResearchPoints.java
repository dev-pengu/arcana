package io.pengudev.arcana.common.research;

import io.pengudev.arcana.Persistable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * One player's research points: a whole, positive count per aspect id; and the aspects they have
 * discovered, besides the primals, which everyone knows.
 *
 * <p>
 * Kept by id rather than by aspect, so that points in an aspect that isn't registered now, e.g.
 * after an addon is removed, come back if it returns.
 */
public final class ResearchPoints implements Persistable {

    private final Map<ResourceLocation, Integer> points = new LinkedHashMap<>();
    private boolean startingPointsGiven;
    private final Set<ResourceLocation> discovered = new LinkedHashSet<>();

    public int get(ResourceLocation aspect) {
        return points.getOrDefault(aspect, 0);
    }

    public void set(ResourceLocation aspect, int amount) {
        if (amount > 0) {
            points.put(aspect, amount);
        } else {
            points.remove(aspect);
        }
    }

    public Map<ResourceLocation, Integer> all() {
        return Collections.unmodifiableMap(points);
    }

    public boolean isEmpty() {
        return points.isEmpty() && !startingPointsGiven && discovered.isEmpty();
    }

    public boolean hasDiscovered(ResourceLocation aspect) {
        return discovered.contains(aspect);
    }

    public boolean discover(ResourceLocation aspect) {
        return discovered.add(aspect);
    }

    public boolean forget(ResourceLocation aspect) {
        return discovered.remove(aspect);
    }

    public int forgetAll() {
        int size = discovered.size();
        discovered.clear();
        return size;
    }

    public Set<ResourceLocation> discovered() {
        return Collections.unmodifiableSet(discovered);
    }

    public void setDiscovered(Collection<ResourceLocation> all) {
        discovered.clear();
        discovered.addAll(all);
    }

    public boolean startingPointsGiven() {
        return startingPointsGiven;
    }

    public void setStartingPointsGiven() {
        startingPointsGiven = true;
    }

    public int clear() {
        int size = points.size();
        points.clear();
        return size;
    }

    public void setAll(Map<ResourceLocation, Integer> all) {
        points.clear();
        all.forEach(this::set);
    }

    @Override
    public void load(CompoundTag nbt) {
        points.clear();
        discovered.clear();
        for (Tag entry : nbt.getList("discovered", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
            if (id != null) {
                discovered.add(id);
            }
        }
        startingPointsGiven = nbt.getBoolean("starting_points_given");
        CompoundTag tag = nbt.getCompound("points");
        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                set(id, tag.getInt(key));
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        CompoundTag tag = new CompoundTag();
        points.forEach((id, amount) -> tag.putInt(id.toString(), amount));
        nbt.put("points", tag);
        ListTag found = new ListTag();
        discovered.forEach(id -> found.add(StringTag.valueOf(id.toString())));
        nbt.put("discovered", found);
        if (startingPointsGiven) {
            nbt.putBoolean("starting_points_given", true);
        }
    }

    public static void write(FriendlyByteBuf buf, Map<ResourceLocation, Integer> points) {
        buf.writeMap(points, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
    }

    public static Map<ResourceLocation, Integer> read(FriendlyByteBuf buf) {
        return buf.readMap(LinkedHashMap::new, FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt);
    }
}
