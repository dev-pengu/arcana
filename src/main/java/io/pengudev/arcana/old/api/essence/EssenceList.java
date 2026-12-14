// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence;
//
// import java.util.ArrayList;
// import java.util.Comparator;
// import java.util.Iterator;
// import java.util.LinkedHashMap;
// import java.util.List;
// import java.util.Map.Entry;
//
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import lombok.NoArgsConstructor;
// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.nbt.ListTag;
// import net.minecraft.world.item.ItemStack;
// import org.jetbrains.annotations.NotNull;
//
// @NoArgsConstructor
// public class EssenceList implements Iterable<EssenceStack> {
//
//   private LinkedHashMap<Essence, Integer> essences = new LinkedHashMap<>();
//
//   public EssenceList(ItemStack stack) {
//     // TODO
//   }
//
//   public EssenceList copy() {
//     EssenceList out = new EssenceList();
//     for (EssenceStack stack : this) {
//       out.add(stack.getEssence(), stack.getAmount());
//     }
//     return out;
//   }
//
//   public int size() {
//     return this.essences.size();
//   }
//
//   public boolean isEmpty() { return this.essences.isEmpty(); }
//
//   public int arcanaSize() {
//     int arcana = 0;
//
//     for (EssenceStack stack : this) {
//       arcana += stack.getAmount();
//     }
//
//     return arcana;
//   }
//
//   public Essence[] getEssences() {
//     return this.essences.keySet().toArray(new Essence[0]);
//   }
//
//   public boolean containsEssence(Essence essence) {
//     return this.essences.containsKey(essence);
//   }
//
//   public Essence[] getPrimalEssences() {
//     List<Essence> primals = new ArrayList<>();
//     for (EssenceStack stack : this) {
//       if (stack.getEssence().isPrimal()) {
//         primals.add(stack.getEssence());
//       }
//     }
//     return primals.toArray(new Essence[0]);
//   }
//
//   public Essence[] getEssencesSortedById() {
//     return essences.keySet().stream()
//         .sorted(Comparator.comparing(Essence::getId))
//         .toArray(Essence[]::new);
//   }
//
//   public Essence[] getEssencesSortedByAmount() {
//     return essences.entrySet().stream()
//         .sorted(Comparator.comparingInt(Entry::getValue))
//         .map(Entry::getKey)
//         .toArray(Essence[]::new);
//   }
//
//   public int getAmount(Essence essence) {
//     return this.essences.getOrDefault(essence, 0);
//   }
//
//   /**
//    * @param essence The essence to remove
//    * @param amount amount to remove
//    * @return EssenceStack representing essence that was removed from the list
//    */
//   public EssenceStack drain(Essence essence, int amount) {
//     int drained = amount;
//     if (getAmount(essence) < drained) {
//       drained = getAmount(essence);
//     }
//     EssenceStack stack = new EssenceStack(essence, drained);
//     essences.put(essence, getAmount(essence) - drained);
//     return stack;
//   }
//
//   public boolean reduce(Essence essence, int amount) {
//     if (getAmount(essence) >= amount) {
//       int am = getAmount(essence) - amount;
//       essences.put(essence, am);
//       return true;
//     } else {
//       return false;
//     }
//   }
//
//   public EssenceList remove(Essence essence, int amount) {
//     int am = getAmount(essence) - amount;
//     if (am <= 0) {
//       essences.remove(essence);
//     } else {
//       essences.put(essence, am);
//     }
//     return this;
//   }
//
//   public EssenceList remove(Essence essence) {
//     essences.remove(essence);
//     return this;
//   }
//
//   public EssenceList add(Essence essence, int amount) {
//     if (essences.containsKey(essence)) {
//       int oldAmount = essences.get(essence);
//       amount += oldAmount;
//     }
//
//     essences.put(essence, amount);
//     return this;
//   }
//
//   public EssenceList merge(Essence essence, int amount) {
//     if (essences.containsKey(essence)) {
//       int oldAmount = essences.get(essence);
//       if (amount < oldAmount) {
//         amount = oldAmount;
//       }
//     }
//
//     this.essences.put(essence, amount);
//     return this;
//   }
//
//   public EssenceList add(EssenceList in) {
//     for (EssenceStack stack : in) {
//       add(stack.getEssence(), stack.getAmount());
//     }
//     return this;
//   }
//
//   public EssenceList merge(EssenceList in) {
//     for (EssenceStack stack : in) {
//       merge(stack.getEssence(), stack.getAmount());
//     }
//     return this;
//   }
//
//   @NotNull
//   @Override
//   public Iterator<EssenceStack> iterator() {
//     return essences.entrySet().stream().map(e -> new EssenceStack(e.getKey(), e.getValue())).iterator();
//   }
//
//   public static EssenceList loadFromNBT(CompoundTag tag) {
//     ListTag essenceList = tag.getList("Essences", 10);
//     EssenceList list = new EssenceList();
//     for (int i = 0; i < essenceList.size(); i++) {
//       CompoundTag essence = essenceList.getCompound(i);
//       if (essence.contains("Essence")) {
//         list.add(ArcanaRegistries.ESSENCE.get(essence.getString("Essence")), essence.getInt("Amount"));
//       }
//     }
//     return list;
//   }
//
//   public CompoundTag writeToNBT(CompoundTag tag) {
//     ListTag essenceList = new ListTag();
//     for (EssenceStack stack : this) {
//       CompoundTag essence = new CompoundTag();
//       essence.putString("Essence", stack.getEssence().getId());
//       essence.putInt("Amount", stack.getAmount());
//       essenceList.add(essence);
//     }
//     tag.put("Essences", essenceList);
//     return tag;
//   }
// }
