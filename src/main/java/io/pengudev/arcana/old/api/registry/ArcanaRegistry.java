// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.registry;
//
// import com.google.common.collect.BiMap;
// import com.google.common.collect.HashBiMap;
// import com.mojang.serialization.Codec;
// import com.mojang.serialization.DataResult;
// import io.pengudev.arcana.ArcanaMod;
//
// import java.util.HashMap;
// import java.util.Iterator;
// import java.util.Map;
// import java.util.Optional;
// import java.util.Set;
//
// import lombok.Getter;
// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.nbt.StringTag;
// import net.minecraft.nbt.Tag;
// import net.minecraft.network.FriendlyByteBuf;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraftforge.fml.ModContainer;
// import net.minecraftforge.fml.ModLoadingContext;
// import org.jetbrains.annotations.Nullable;
//
// public abstract class ArcanaRegistry<K, V> implements Iterable<V> {
//
//   public static final Map<ResourceLocation, ArcanaRegistry<?, ?>> REGISTRIES = new HashMap<>();
//
//   protected final BiMap<K, V> registry;
//   @Getter
//   protected final ResourceLocation registryName;
//   @Getter
//   protected boolean frozen = true;
//
//   public ArcanaRegistry(ResourceLocation registryName) {
//     registry = initRegistry();
//     this.registryName = registryName;
//
//     REGISTRIES.put(registryName, this);
//   }
//
//   protected BiMap<K, V> initRegistry() { return HashBiMap.create(); }
//
//   public void freeze() {
//     if (frozen) {
//       throw new IllegalStateException("Registry is already frozen");
//     }
//
//     if (!checkActiveModContainerIsArcana()) {
//       return;
//     }
//     this.frozen = true;
//   }
//
//   public void unfreeze() {
//     if (!frozen) {
//       throw new IllegalStateException("Registry is already unfrozen");
//     }
//
//     if (!checkActiveModContainerIsArcana()) {
//       return;
//     }
//     this.frozen = false;
//   }
//
//   public <T extends V> T register(K key, T obj) {
//     if (frozen) {
//       throw new IllegalStateException("[register] registry %s has been frozen".formatted(registryName));
//     }
//     if (containsKey(key)) {
//       throw new IllegalStateException("[register] registry %s contains key %s already".formatted(registryName, key));
//     }
//     registry.put(key, obj);
//     return obj;
//   }
//
//   public <T extends V> T replace(K key, T value) {
//     if (frozen) {
//       throw new IllegalStateException("[register] registry %s has been frozen".formatted(registryName));
//     }
//     if (!containsKey(key)) {
//       ArcanaMod.log().warn("[register] couldn't find key %s in registry %s to replace".formatted(registryName, key));
//     }
//     registry.put(key, value);
//     return value;
//   }
//
//   public <T extends V> T registerOrOverride(K key, T value) {
//     if (frozen) {
//       throw new IllegalStateException("[register] registry %s has been frozen".formatted(registryName));
//     }
//     registry.put(key, value);
//     return value;
//   }
//
//   @Override
//   public Iterator<V> iterator() { return registry.values().iterator(); }
//
//   public Set<V> values() { return registry.values(); }
//
//   public Set<K> keys() { return registry.keySet(); }
//
//   public Set<Map.Entry<K, V>> entries() { return registry.entrySet(); }
//
//   public Map<K, V> registry() { return registry; }
//
//   public boolean containsKey(K key) {
//     return registry.containsKey(key);
//   }
//
//   public boolean containsValue(V value) {
//     return registry.containsValue(value);
//   }
//
//   public K getKey(V obj) {
//     return registry.inverse().get(obj);
//   }
//
//   public K getOrDefaultKey(V obj, K defaultKey) {
//     return registry.inverse().getOrDefault(obj, defaultKey);
//   }
//
//   public V getOrDefault(K key, V defaultValue) {
//     return registry.getOrDefault(key, defaultValue);
//   }
//
//   @Nullable
//   public V get(K key) {
//     return registry.get(key);
//   }
//
//   public abstract void writeBuf(V value, FriendlyByteBuf buf);
//
//   @Nullable
//   public abstract V readBuf(FriendlyByteBuf buf);
//
//   public abstract Tag saveToNBT(V value);
//
//   @Nullable
//   public abstract V loadFromNBT(Tag tag);
//
//   public boolean remove(K key) {
//     return registry.remove(key) != null;
//   }
//
//   public abstract Codec<V> codec();
//
//   @SuppressWarnings("BooleanMethodIsAlwaysInverted")
//   private boolean checkActiveModContainerIsArcana() {
//     ModContainer container = ModLoadingContext.get().getActiveContainer();
//     return container != null && (container.getModId().equals(ArcanaMod.MODID) || container.getModId().equals("minecraft"));
//   }
//
//   public static class StringKeyRegistry<V> extends ArcanaRegistry<String, V> {
//     public StringKeyRegistry(ResourceLocation registryName) { super(registryName); }
//
//     @Override
//     public void writeBuf(V value, FriendlyByteBuf buf) {
//       buf.writeBoolean(containsValue(value));
//       if (containsValue(value)) {
//         buf.writeUtf(getKey(value));
//       }
//     }
//
//     @Override
//     public V readBuf(FriendlyByteBuf buf) {
//       if (buf.readBoolean()) {
//         return get(buf.readUtf());
//       }
//       return null;
//     }
//
//     @Override
//     public Tag saveToNBT(V value) {
//       if (containsValue(value)) {
//         return StringTag.valueOf(getKey(value));
//       }
//       return new CompoundTag();
//     }
//
//     @Override
//     public V loadFromNBT(Tag tag) {
//       return get(tag.getAsString());
//     }
//
//     @Override
//     public Codec<V> codec() {
//       return Codec.STRING
//               .flatXmap(
//                       str -> Optional.ofNullable(this.get(str)).map(DataResult::success)
//                               .orElseGet(() -> DataResult
//                                       .error(() -> "Unknown registry key in " + this.registryName + ": " + str)),
//                       obj -> Optional.ofNullable(this.getKey(obj)).map(DataResult::success)
//                               .orElseGet(() -> DataResult.error(
//                                       () -> "Unknown registry element in " + this.registryName + ": " + obj)));
//     }
//   }
//
//   public static class ResourceLocationKeyRegistry<V> extends ArcanaRegistry<ResourceLocation, V> {
//     public ResourceLocationKeyRegistry(ResourceLocation registryName) { super(registryName); }
//
//     @Override
//     public void writeBuf(V value, FriendlyByteBuf buf) {
//       buf.writeBoolean(containsValue(value));
//       if (containsValue(value)) {
//         buf.writeUtf(getKey(value).toString());
//       }
//     }
//
//     @Override
//     public V readBuf(FriendlyByteBuf buf) {
//       if (buf.readBoolean()) {
//         return get(new ResourceLocation(buf.readUtf()));
//       }
//       return null;
//     }
//
//     @Override
//     public Tag saveToNBT(V value) {
//       if (containsValue(value)) {
//         return StringTag.valueOf(getKey(value).toString());
//       }
//       return new CompoundTag();
//     }
//
//     @Override
//     public V loadFromNBT(Tag tag) {
//       return get(new ResourceLocation(tag.getAsString()));
//     }
//
//     @Override
//     public Codec<V> codec() {
//       return ResourceLocation.CODEC
//               .flatXmap(
//                       rl -> Optional.ofNullable(this.get(rl)).map(DataResult::success)
//                               .orElseGet(() -> DataResult
//                                       .error(() -> "Unknown registry key in " + this.registryName + ": " + rl)),
//                       obj -> Optional.ofNullable(this.getKey(obj)).map(DataResult::success)
//                               .orElseGet(() -> DataResult.error(
//                                       () -> "Unknown registry element in " + this.registryName + ": " + obj)));
//     }
//   }
// }
