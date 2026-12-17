package io.pengudev.arcana.common.research;

import io.pengudev.arcana.Persistable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One player's research points: a whole, positive count per aspect id.
 *
 * <p>
 * Kept by id rather than by aspect, so that points in an aspect that isn't registered now, e.g.
 * after an addon is removed, come back if it returns.
 */
public final class ResearchPoints implements Persistable {

    private final Map<ResourceLocation, Integer> points = new LinkedHashMap<>();
    private boolean startingPointsGiven;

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
        return points.isEmpty() && !startingPointsGiven;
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
