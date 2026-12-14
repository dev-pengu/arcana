// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.research;
//
// import io.pengudev.arcana.api.essence.Essence;
// import java.util.function.Function;
// import java.util.stream.Stream;
// import net.minecraft.world.entity.EntityType;
// import net.minecraft.world.item.ItemStack;
//
// public interface ResearchTrigger<T> {
//     T trigger();
//
//     /**
//      * Allows the ability to select a specific research trigger class type during stream processing.
//      * <br>
//      * Example Usage:
//      *
//      * <pre>
//      *      {@literal List<ItemStack>} triggerItems =
//      *      triggers.stream
//      *          .flatMap(ResearchTrigger.select(ItemStackResearchTrigger.class))
//      *          .map(ResearchTrigger::trigger)
//      *          .toList();
//      * </pre>
//      * @param clazz the research trigger class
//      * @return stream of selected research trigger class type or empty stream
//      * @param <S> the source parameter type, typically from a stream function
//      * @param <R> the research trigger type
//      */
//     static <S, R extends ResearchTrigger<?>> Function<S, Stream<R>> select(Class<R> clazz) {
//             return e -> clazz.isInstance(e) ?  Stream.of(clazz.cast(e)) : Stream.empty();
//     }
//
//     record ItemStackResearchTrigger(ItemStack trigger) implements ResearchTrigger<ItemStack> { }
//     record EssenceResearchTrigger(Essence trigger) implements ResearchTrigger<Essence> { }
//     record EntityTrigger(EntityType<?> trigger) implements ResearchTrigger<EntityType<?>> { }
// }
