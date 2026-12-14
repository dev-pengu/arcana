// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.registry;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.essence.Essence;
// import java.util.List;
//
//
// public class EssenceRegistry extends ArcanaRegistry.StringKeyRegistry<Essence> {
//
//   public EssenceRegistry() {
//     super(ArcanaMod.rl("essence"));
//   }
//
//   public List<Essence> getPrimalEssences() {
//     return values().stream()
//         .filter(Essence::isPrimal)
//         .toList();
//   }
//
//   public List<Essence> getCompoundEssences() {
//     return values().stream()
//         .filter(e -> !e.isPrimal())
//         .toList();
//   }
//
//
// }
