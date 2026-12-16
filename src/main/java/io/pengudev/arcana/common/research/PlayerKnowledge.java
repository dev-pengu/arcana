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
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The ids of the knowledge one player has unlocked, in the order they unlocked it, with a
 * {@link KnowledgeChecksum} kept up to date as ids are added and removed.
 *
 * <p>
 * Ids are kept even when no knowledge with that id is loaded, e.g. after a datapack is removed, so
 * that the player gets it back if the datapack returns.
 */
public final class PlayerKnowledge implements Persistable {

    private final Set<ResourceLocation> unlocked = new LinkedHashSet<>();
    private KnowledgeChecksum checksum = KnowledgeChecksum.EMPTY;

    public boolean has(ResourceLocation id) {
        return unlocked.contains(id);
    }

    /** Returns the unlocked ids, as a read-only view. */
    public Set<ResourceLocation> ids() {
        return Collections.unmodifiableSet(unlocked);
    }

    /** Returns the checksum of the unlocked ids. */
    public KnowledgeChecksum checksum() {
        return checksum;
    }

    /** @return whether the id wasn't there yet */
    public boolean add(ResourceLocation id) {
        if (!unlocked.add(id)) {
            return false;
        }
        checksum = checksum.plus(id);
        return true;
    }

    /** @return whether the id was there */
    public boolean remove(ResourceLocation id) {
        if (!unlocked.remove(id)) {
            return false;
        }
        checksum = checksum.minus(id);
        return true;
    }

    /** @return how many ids were removed */
    public int clear() {
        int size = unlocked.size();
        unlocked.clear();
        checksum = KnowledgeChecksum.EMPTY;
        return size;
    }

    public void set(Collection<ResourceLocation> ids) {
        unlocked.clear();
        unlocked.addAll(ids);
        checksum = KnowledgeChecksum.of(unlocked);
    }

    @Override
    public void load(CompoundTag nbt) {
        unlocked.clear();
        for (Tag tag : nbt.getList("unlocked", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getAsString());
            if (id != null) {
                unlocked.add(id);
            }
        }
        checksum = KnowledgeChecksum.of(unlocked);
    }

    @Override
    public void save(CompoundTag nbt) {
        ListTag list = new ListTag();
        unlocked.forEach(id -> list.add(StringTag.valueOf(id.toString())));
        nbt.put("unlocked", list);
    }

    public static void write(FriendlyByteBuf buf, Collection<ResourceLocation> ids) {
        buf.writeCollection(ids, FriendlyByteBuf::writeResourceLocation);
    }

    public static Set<ResourceLocation> read(FriendlyByteBuf buf) {
        return buf.readCollection(LinkedHashSet::new, FriendlyByteBuf::readResourceLocation);
    }
}
