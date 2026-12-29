package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.ArcanaAPI;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

public abstract class ArcanaRegistry<K, V> implements Iterable<V> {

    public static final Map<ResourceLocation, ArcanaRegistry<?, ?>> REGISTERED = new HashMap<>();

    protected final Map<K, V> entries;
    protected final Map<V, K> reversed;
    protected final Map<String, SortedView<K, V>> sortedCaches;
    @Getter
    protected final ResourceLocation registryName;
    @Getter
    // Open for registration during mod loading, frozen once loading completes (see CommonProxy#loadComplete).
    protected boolean frozen = false;
    @Getter
    protected int version = 0;

    /** Creates a registry that iterates in no particular order. */
    public ArcanaRegistry(ResourceLocation registryName) {
        this(registryName, false);
    }

    /**
     * @param ordered whether iterating the registry visits entries in the order they were registered.
     *                This costs a little memory per entry, so only turn it on for registries whose
     *                order is shown to players or otherwise matters.
     */
    public ArcanaRegistry(ResourceLocation registryName, boolean ordered) {
        this.entries = ordered ? new LinkedHashMap<>() : new HashMap<>();
        this.reversed = new HashMap<>();
        this.registryName = registryName;
        this.sortedCaches = new ConcurrentHashMap<>();
        REGISTERED.put(registryName, this);
    }

    public boolean containKey(K key) {
        return entries.containsKey(key);
    }

    public boolean containValue(V value) {
        return entries.containsValue(value);
    }

    public void freeze() {
        if (frozen) {
            throw new IllegalStateException("Attempted to freeze an already frozen registry!");
        }

        if (checkActiveModContainer()) {
            return;
        }

        this.frozen = true;
    }

    public void unfreeze() {
        if (!frozen) {
            throw new IllegalStateException("Attempted to unfreeze an already unfrozen registry!");
        }

        if (checkActiveModContainer()) {
            return;
        }

        this.frozen = false;
        // Entries may change while it is open again, so sorted views worked out before would be stale.
        sortedCaches.clear();
    }

    public <T extends V> T register(K key, T value) {
        if (entries.containsKey(key)) {
            throw new IllegalStateException(
                    "[register] Attempted to register a duplicate key: %s to %s".formatted(key, registryName));
        }
        return registerOrOverride(key, value);
    }

    public void remap(K oldKey, K newKey) {
        if (frozen) {
            throw new IllegalStateException("[register] Registry %s is frozen".formatted(registryName));
        }

        if (entries.containsKey(oldKey) || !entries.containsKey(newKey)) {
            return;
        }
        V newValue = entries.get(newKey);
        entries.put(oldKey, newValue);
        version++;
    }

    @Nullable
    public <T extends V> T replace(K key, T value) {
        return registerOrOverride(key, value);
    }

    public <T extends V> T registerOrOverride(K key, T value) {
        if (frozen) {
            throw new IllegalStateException("[register] Registry %s is frozen".formatted(registryName));
        }
        entries.put(key, value);
        reversed.put(value, key);
        version++;
        return value;
    }

    @NotNull
    @Override
    public @UnmodifiableView Iterator<V> iterator() {
        return registry().values().iterator();
    }

    public @UnmodifiableView Set<V> values() {
        return Collections.unmodifiableMap(reversed).keySet();
    }

    public @UnmodifiableView Set<K> keys() {
        return registry().keySet();
    }

    public @UnmodifiableView Set<Map.Entry<K, V>> entries() {
        return registry().entrySet();
    }

    public @UnmodifiableView Map<K, V> registry() {
        return Collections.unmodifiableMap(entries);
    }

    public void clear() {
        if (frozen) {
            throw new IllegalArgumentException("Registry is frozen!");
        }
        entries.clear();
        reversed.clear();
        version++;
    }

    @Nullable
    public V get(K key) {
        return entries.get(key);
    }

    public V getOrDefault(K key, V defaultValue) {
        return entries.getOrDefault(key, defaultValue);
    }

    public K getKey(V value) {
        return reversed.get(value);
    }

    public K getOrDefaultKey(V value, K defaultKey) {
        return reversed.getOrDefault(value, defaultKey);
    }

    public abstract void writeBuf(V value, FriendlyByteBuf buf);

    @Nullable
    public abstract V readBuf(FriendlyByteBuf buf);

    public abstract Tag saveToNBT(V value);

    @Nullable
    public abstract V loadFromNBT(Tag tag);

    public boolean remove(K name) {
        var value = entries.remove(name);
        if (value != null) {
            reversed.remove(value);
            version++;
            return true;
        }
        return false;
    }

    public abstract Codec<V> codec();

    /**
     * Returns true when a mod other than the registry's owner, Open Computers or Minecraft is the active
     * container, i.e. when the caller is not allowed to freeze or unfreeze this registry. Outside of mod loading
     * there is no active container, which means our own code is calling, so that is allowed.
     */
    private boolean checkActiveModContainer() {
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        if (container == null) {
            return false;
        }
        String modId = container.getModId();
        return !modId.equals(this.registryName.getNamespace()) &&
                !modId.equals(ArcanaAPI.MOD_ID) &&
                !modId.equals("minecraft");
    }

    /**
     * Returns a sorted view of the registry, worked out afresh. Prefer a cached one where possible:
     * {@link #sorted(SortComparator, BiPredicate, String)}.
     *
     * @param sortComparator the {@link SortComparator} to order entries by, comparing either their keys or values.
     * @return the sorted registry map, unmodifiable.
     * @throws IllegalStateException if the registry is not frozen yet.
     */
    public Map<K, V> sorted(SortComparator<K, V> sortComparator) {
        return sorted(sortComparator, null, null);
    }

    /**
     * Returns a sorted view of the registry, cached under {@code cacheKey} if one is given. See
     * {@link #sorted(SortComparator, BiPredicate, String)}.
     */
    public Map<K, V> sorted(SortComparator<K, V> sortComparator, @Nullable String cacheKey) {
        return sorted(sortComparator, null, cacheKey);
    }

    /**
     * Returns a sorted view of the registry, keeping only the entries {@code filter} accepts. If a cacheKey is given
     * the result is cached under it, and later calls with the same key return the cached view without filtering or
     * sorting again, whatever comparator and filter they pass: use one key per comparator and filter.
     *
     * @param sortComparator the {@link SortComparator} to order entries by, comparing either their keys or values.
     * @param filter         which entries to keep, or null to keep them all.
     * @param cacheKey       the key to cache the view under and look it up by, or null not to cache it.
     * @return the sorted registry map, unmodifiable.
     * @throws IllegalStateException if the registry is not frozen yet.
     */
    public Map<K, V> sorted(SortComparator<K, V> sortComparator, @Nullable BiPredicate<K, V> filter,
                            @Nullable String cacheKey) {
        return sortedView(sortComparator, filter, cacheKey).map();
    }

    /**
     * The values of {@link #sorted(SortComparator, BiPredicate, String)} as a list, for looking entries up by their
     * place in the order. Cached with the map under the same key.
     *
     * @return the sorted values, unmodifiable.
     * @throws IllegalStateException if the registry is not frozen yet.
     */
    public List<V> sortedValues(SortComparator<K, V> sortComparator, @Nullable BiPredicate<K, V> filter,
                                @Nullable String cacheKey) {
        return sortedView(sortComparator, filter, cacheKey).values();
    }

    private SortedView<K, V> sortedView(SortComparator<K, V> sortComparator, @Nullable BiPredicate<K, V> filter,
                                        @Nullable String cacheKey) {
        if (!frozen) {
            throw new IllegalStateException("Attempted to sort an unfrozen registry");
        }
        if (cacheKey == null) {
            return sort(sortComparator, filter);
        }
        return sortedCaches.computeIfAbsent(cacheKey, key -> sort(sortComparator, filter));
    }

    private SortedView<K, V> sort(SortComparator<K, V> sortComparator, @Nullable BiPredicate<K, V> filter) {
        Comparator<Entry<K, V>> order = sortComparator.isKey() ?
                Entry.comparingByKey(sortComparator.keyComparator()) :
                Entry.comparingByValue(sortComparator.valueComparator());
        LinkedHashMap<K, V> map = new LinkedHashMap<>();
        entries.entrySet().stream()
                .filter(entry -> filter == null || filter.test(entry.getKey(), entry.getValue()))
                .sorted(order)
                .forEachOrdered(entry -> map.put(entry.getKey(), entry.getValue()));
        return new SortedView<>(Collections.unmodifiableMap(map), List.copyOf(map.values()));
    }

    /** A sorted view of the registry: the map in order, and its values as a list. */
    public record SortedView<K, V>(Map<K, V> map, List<V> values) {}

    /** What to order a registry's entries by: their keys or their values, exactly one of the two. */
    public record SortComparator<K, V>(@Nullable Comparator<K> keyComparator, @Nullable Comparator<V> valueComparator) {

        public SortComparator {
            if ((keyComparator == null) == (valueComparator == null)) {
                throw new IllegalArgumentException("Give exactly one of a key comparator and a value comparator");
            }
        }

        public static <K, V> SortComparator<K, V> key(Comparator<K> comparator) {
            return new SortComparator<>(comparator, null);
        }

        public static <K, V> SortComparator<K, V> value(Comparator<V> comparator) {
            return new SortComparator<>(null, comparator);
        }

        public boolean isKey() {
            return keyComparator != null;
        }
    }

    public static class StringKeyed<V> extends ArcanaRegistry<String, V> {

        public StringKeyed(ResourceLocation registryName) {
            super(registryName);
        }

        /** See {@link ArcanaRegistry#ArcanaRegistry(ResourceLocation, boolean)}. */
        public StringKeyed(ResourceLocation registryName, boolean ordered) {
            super(registryName, ordered);
        }

        @Override
        public void writeBuf(V value, FriendlyByteBuf buf) {
            buf.writeBoolean(containValue(value));
            if (containValue(value)) {
                buf.writeUtf(getKey(value));
            }
        }

        @Override
        public @Nullable V readBuf(FriendlyByteBuf buf) {
            if (buf.readBoolean()) {
                return get(buf.readUtf());
            }
            return null;
        }

        @Override
        public Tag saveToNBT(V value) {
            if (containValue(value)) {
                return StringTag.valueOf(getKey(value));
            }
            return new CompoundTag();
        }

        @Override
        public @Nullable V loadFromNBT(Tag tag) {
            return get(tag.getAsString());
        }

        @Override
        public Codec<V> codec() {
            return Codec.STRING.flatXmap(
                    key -> Optional.ofNullable(this.get(key)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry key in %s: %s".formatted(this.registryName, key))),
                    val -> Optional.ofNullable(this.getKey(val)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry value in %s: %s".formatted(this.registryName, val))));
        }
    }

    public static class RLKeyed<V> extends ArcanaRegistry<ResourceLocation, V> {

        public RLKeyed(ResourceLocation registryName) {
            super(registryName);
        }

        /** See {@link ArcanaRegistry#ArcanaRegistry(ResourceLocation, boolean)}. */
        public RLKeyed(ResourceLocation registryName, boolean ordered) {
            super(registryName, ordered);
        }

        @Override
        public void writeBuf(V value, FriendlyByteBuf buf) {
            buf.writeBoolean(containValue(value));
            if (containValue(value)) {
                buf.writeUtf(getKey(value).toString());
            }
        }

        @Override
        public @Nullable V readBuf(FriendlyByteBuf buf) {
            if (buf.readBoolean()) {
                return get(ResourceLocation.parse(buf.readUtf()));
            }
            return null;
        }

        @Override
        public Tag saveToNBT(V value) {
            if (containValue(value)) {
                return StringTag.valueOf(getKey(value).toString());
            }
            return new CompoundTag();
        }

        @Override
        public @Nullable V loadFromNBT(Tag tag) {
            return get(ResourceLocation.parse(tag.getAsString()));
        }

        @Override
        public Codec<V> codec() {
            return ResourceLocation.CODEC.flatXmap(
                    key -> Optional.ofNullable(this.get(key)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry key in %s: %s".formatted(this.registryName, key))),
                    val -> Optional.ofNullable(this.getKey(val)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry value in %s: %s".formatted(this.registryName, val))));
        }
    }
}
