// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.research;
//
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.essence.EssenceStack;
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import io.pengudev.arcana.api.registry.ResearchCategoryRegistry;
// import lombok.Getter;
// import lombok.Setter;
// import lombok.experimental.Accessors;
// import net.minecraft.Util;
// import net.minecraft.network.chat.Component;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.item.ItemStack;
// import org.apache.commons.lang3.ArrayUtils;
//
// import java.util.ArrayList;
// import java.util.Comparator;
// import java.util.List;
//
// @Getter
// @Setter
// @Accessors(chain = true)
// public class ResearchItem {
//     private final ResourceLocation id;
//     private final ResourceLocation category;
//     private final List<EssenceStack> tags;
//     private final DisplayCell display;
//     private final ItemStack iconItem;
//     private final ResourceLocation iconResource;
//     private int complexity;
//     private boolean special;
//     private boolean virtual;
//     private boolean concealed;
//     private boolean hidden;
//     private boolean lost;
//     private boolean autoUnlock;
//     private ResearchTrigger<?>[] researchTriggers;
//     private ResearchPage[] pages = null; // TODO do i want this here?
//
//     public ResearchItem(ResourceLocation id, ResourceLocation category) {
//         this.id = id;
//         this.category = category;
//         this.tags = new ArrayList<>();
//         this.iconResource = null;
//         this.iconItem = null;
//         this.display = new DisplayCell();
//         this.virtual = true;
//     }
//
//     public ResearchItem(ResourceLocation id, ResourceLocation category, List<EssenceStack> tags, int col, int row, int complexity, ResourceLocation icon) {
//         this.id = id;
//         this.category = category;
//         this.tags = tags;
//         this.iconResource = icon;
//         this.iconItem = null;
//         this.display = new DisplayCell(col, row);
//         this.complexity = Math.min(3, Math.max(1, complexity));
//     }
//
//     public ResearchItem(ResourceLocation id, ResourceLocation category, List<EssenceStack> tags, int col, int row, int complexity, ItemStack icon) {
//         this.id = id;
//         this.category = category;
//         this.tags = tags;
//         this.iconResource = null;
//         this.iconItem = icon;
//         this.display = new DisplayCell(col, row);
//         this.complexity = Math.min(3, Math.max(1, complexity));
//     }
//
//     public ResearchItem addResearchTrigger(ResearchTrigger<?> trigger) {
//         if (this.researchTriggers == null) {
//             this.researchTriggers = new ResearchTrigger<?>[0];
//         }
//         this.researchTriggers = ArrayUtils.add(this.researchTriggers, trigger);
//         return this;
//     }
//
//     public ResearchItem setResearchTriggers(ResearchTrigger<?>... triggers) {
//         this.researchTriggers = triggers;
//         return this;
//     }
//
//     public ResearchItem register() {
//         ((ResearchCategoryRegistry)ArcanaRegistries.RESEARCH_CATEGORIES).addResearch(this);
//         return this;
//     }
//
//     public Component getDisplayName() {
//         return Component.translatable(getDisplayId());
//     }
//
//     public String getDisplayId() {
//         return Util.makeDescriptionId("research.name", id);
//     }
//
//     public Component getText() {
//         return Component.translatable(Util.makeDescriptionId("research.text", id));
//     }
//
//     public Essence getResearchPrimaryTag() {
//         if (this.tags != null) {
//             return tags.stream().sorted(Comparator.comparingInt(EssenceStack::getAmount))
//                     .map(EssenceStack::getEssence)
//                     .findFirst()
//                     .orElse(null);
//
//         }
//         return null;
//     }
// }
