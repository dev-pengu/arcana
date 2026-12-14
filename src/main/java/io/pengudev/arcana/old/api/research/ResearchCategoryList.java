// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.research;
//
// import lombok.Getter;
// import lombok.Setter;
// import net.minecraft.resources.ResourceLocation;
//
// import java.util.HashMap;
// import java.util.Map;
//
// @Getter
// @Setter
// public class ResearchCategoryList {
//     private DisplayCell minDisplay;
//     private DisplayCell maxDisplay;
//     private ResourceLocation icon;
//     private ResourceLocation background;
//     private Map<ResourceLocation, ResearchItem> research = new HashMap<>();
//
//     public ResearchCategoryList(ResourceLocation icon, ResourceLocation background) {
//         this.icon = icon;
//         this.background = background;
//         this.minDisplay = new DisplayCell();
//         this.maxDisplay = new DisplayCell();
//     }
//
//     public void setMinDisplayColumn(int value) {
//         this.minDisplay.setColumn(value);
//     }
//
//     public void setMinDisplayRow(int value) {
//         this.minDisplay.setRow(value);
//     }
//
//     public void setMaxDisplayColumn(int value) {
//         this.maxDisplay.setColumn(value);
//     }
//
//     public void setMaxDisplayRow(int value) {
//         this.maxDisplay.setRow(value);
//     }
// }
