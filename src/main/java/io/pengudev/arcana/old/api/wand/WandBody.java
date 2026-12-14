// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.wand;
//
// import io.pengudev.arcana.api.research.Researchable;
// import lombok.Getter;
// import lombok.Setter;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.item.ItemStack;
//
// @Getter
// @Setter
// public class WandBody implements Researchable {
//     protected String tag;
//     protected int craftCost;
//     protected int arcanaCapacity;
//     protected ResourceLocation texture;
//     protected ItemStack item;
//     protected ComponentTickSubscription onUpdate;
//     boolean glow;
//
//     public WandBody(String tag, int arcanaCapacity, ItemStack item, int craftCost, ResourceLocation texture) {
//         this.tag = tag;
//         this.arcanaCapacity = arcanaCapacity;
//         this.item = item;
//         this.craftCost = craftCost;
//         this.texture = texture;
//     }
//
//     public WandBody(String tag, int arcanaCapacity, ItemStack item, int craftCost, ResourceLocation texture, ComponentTickSubscription onUpdate) {
//         this.tag = tag;
//         this.arcanaCapacity = arcanaCapacity;
//         this.item = item;
//         this.craftCost = craftCost;
//         this.texture = texture;
//         this.onUpdate = onUpdate;
//     }
//
//     @Override
//     public ResourceLocation getResearchKey() { return ResourceLocation.fromNamespaceAndPath("arcana", "ROD_" + getTag()); }
// }
