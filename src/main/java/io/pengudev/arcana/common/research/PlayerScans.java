package io.pengudev.arcana.common.research;

import io.pengudev.arcana.Persistable;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What one player has scanned, in the order they scanned it. Scans of things that aren't installed
 * any more are kept, so they count again if the mod returns.
 */
public final class PlayerScans implements Persistable {

    private final Set<ScanTarget> scanned = new LinkedHashSet<>();

    public boolean has(ScanTarget target) {
        return scanned.contains(target);
    }

    public Set<ScanTarget> all() {
        return Collections.unmodifiableSet(scanned);
    }

    public boolean isEmpty() {
        return scanned.isEmpty();
    }

    public boolean add(ScanTarget target) {
        return scanned.add(target);
    }

    public boolean remove(ScanTarget target) {
        return scanned.remove(target);
    }

    public int clear() {
        int size = scanned.size();
        scanned.clear();
        return size;
    }

    public void set(Collection<ScanTarget> targets) {
        scanned.clear();
        scanned.addAll(targets);
    }

    @Override
    public void load(CompoundTag nbt) {
        scanned.clear();
        for (Tag tag : nbt.getList("scans", Tag.TAG_STRING)) {
            ScanTarget target = ScanTarget.parse(tag.getAsString());
            if (target != null) {
                scanned.add(target);
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        ListTag list = new ListTag();
        scanned.forEach(target -> list.add(StringTag.valueOf(target.toString())));
        nbt.put("scans", list);
    }

    public static void write(FriendlyByteBuf buf, Collection<ScanTarget> targets) {
        buf.writeCollection(targets, (b, target) -> b.writeUtf(target.toString()));
    }

    public static Set<ScanTarget> read(FriendlyByteBuf buf) {
        Set<ScanTarget> targets = new LinkedHashSet<>();
        int count = buf.readVarInt();
        for (int i = 0; i < count; i++) {
            ScanTarget target = ScanTarget.parse(buf.readUtf());
            if (target != null) {
                targets.add(target);
            }
        }
        return targets;
    }
}
