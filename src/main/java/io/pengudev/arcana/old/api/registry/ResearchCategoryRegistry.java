// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.registry;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.research.ResearchCategoryList;
// import io.pengudev.arcana.api.research.ResearchItem;
// import net.minecraft.Util;
// import net.minecraft.network.chat.Component;
// import net.minecraft.resources.ResourceLocation;
//
// import java.util.Collection;
// import java.util.Map;
//
// public class ResearchCategoryRegistry extends ArcanaRegistry.ResourceLocationKeyRegistry<ResearchCategoryList> {
//
//     public ResearchCategoryRegistry() {
//         super(ArcanaMod.rl("research_categories"));
//     }
//
//     public static Component getCategoryName(ResourceLocation id) {
//         return Component.translatable(Util.makeDescriptionId("research.category", id));
//     }
//
//     public ResearchItem getResearch(ResourceLocation id) {
//         return values().stream()
//                 .map(ResearchCategoryList::getResearch)
//                 .map(Map::values)
//                 .flatMap(Collection::stream)
//                 .filter(ri -> ri.getId().equals(id))
//                 .findFirst()
//                 .orElse(null);
//     }
//
//     public void registerCategory(ResourceLocation id, ResourceLocation icon, ResourceLocation background) {
//         register(id, new ResearchCategoryList(icon, background));
//     }
//
//     public void addResearch(ResearchItem researchItem) {
//         ResearchCategoryList categoryList = get(researchItem.getCategory());
//         if (categoryList != null && !categoryList.getResearch().containsKey(researchItem.getId())) {
//             if (!researchItem.isVirtual()) {
//                 for (ResearchItem item : categoryList.getResearch().values()) {
//                     if (item.getDisplay().getColumn() == researchItem.getDisplay().getColumn() &&
//                             item.getDisplay().getRow() == researchItem.getDisplay().getRow()) {
//                         ArcanaMod.log().error("Research " + researchItem.getDisplayId() + " not added as it overlaps with existing research " + item.getDisplayId());
//                         return;
//                     }
//                 }
//             }
//
//             categoryList.getResearch().put(researchItem.getId(), researchItem);
//             if (researchItem.getDisplay().getColumn() < categoryList.getMinDisplay().getColumn()) {
//                 categoryList.setMinDisplayColumn(researchItem.getDisplay().getColumn());
//             }
//
//             if (researchItem.getDisplay().getRow() < categoryList.getMinDisplay().getRow()) {
//                 categoryList.setMinDisplayRow(researchItem.getDisplay().getRow());
//             }
//
//             if (researchItem.getDisplay().getColumn() > categoryList.getMaxDisplay().getColumn()) {
//                 categoryList.setMaxDisplayColumn(researchItem.getDisplay().getColumn());
//             }
//
//             if (researchItem.getDisplay().getRow() > categoryList.getMaxDisplay().getRow()) {
//                 categoryList.setMaxDisplayRow(researchItem.getDisplay().getRow());
//             }
//         }
//     }
// }
