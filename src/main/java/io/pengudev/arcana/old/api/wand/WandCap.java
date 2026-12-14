// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.wand;
//
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.research.Researchable;
// import lombok.Getter;
// import lombok.Setter;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.item.ItemStack;
//
// import java.util.List;
//
// @Getter
// @Setter
// public class WandCap implements Researchable {
//     private String tag;
//     private int craftCost;
//     private float baseArcanaDiscount;
//     private List<Essence> specialArcanaDiscountEssences;
//     private float specialArcanaDiscount;
//     private ResourceLocation texture;
//     private ItemStack item;
//
//     public WandCap(String tag, int craftCost, float baseArcanaDiscount, ResourceLocation texture, ItemStack item) {
//         this.tag = tag;
//         this.craftCost = craftCost;
//         this.baseArcanaDiscount = baseArcanaDiscount;
//         this.texture = texture;
//         this.item = item;
//         specialArcanaDiscountEssences = null;
//     }
//
//     public WandCap(String tag, int craftCost, float baseArcanaDiscount, List<Essence> specialArcanaDiscountEssences, float specialArcanaDiscount, ResourceLocation texture, ItemStack item) {
//         this.tag = tag;
//         this.craftCost = craftCost;
//         this.baseArcanaDiscount = baseArcanaDiscount;
//         this.specialArcanaDiscountEssences = specialArcanaDiscountEssences;
//         this.specialArcanaDiscount = specialArcanaDiscount;
//         this.texture = texture;
//         this.item = item;
//     }
//
//     @Override
//     public ResourceLocation getResearchKey() {
//         return ResourceLocation.fromNamespaceAndPath("arcana", "CAP_" + getTag());
//     }
// }
