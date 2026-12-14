// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence;
//
// import io.pengudev.arcana.api.essence.capability.EssenceHandler;
// import org.jetbrains.annotations.NotNull;
//
// /**
//  * This interface represents an Essence Container.
//  */
// public interface EssenceContainer {
//
//     /**
//      *
//      * @return EssenceStack representing the essence in the container, {@link Essence#EMPTY} if the container is empty.
//      */
//     @NotNull
//     EssenceStack getEssence();
//
//     /**
//      * @return Current amount of essence in the container
//      */
//     int getEssenceAmount();
//
//     /**
//      * @return Capacity of this essence container
//      */
//     int getCapacity();
//
//     /**
//      * @param stack EssenceStack holding the Essence to be queried
//      * @return If the tank can hold the essence (EVER, not at the time of query).
//      */
//     boolean isEssenceValid(EssenceStack stack);
//
//     /**
//      * @param resource EssenceStack attempting to fill the container
//      * @param action if SIMULATE, the fill will only be simulated
//      * @return Amount of Essence that was accepted (or would be, if simulated) by the tank
//      */
//     int fill(EssenceStack resource, EssenceHandler.EssenceAction action);
//
//     /**
//      * @param maxDrain Maximum amount of essence to be removed from the container
//      * @param action if SIMULATE, the drain will only be simulated
//      * @return Amount of essence that was removed (or would be, if simulated) from the container
//      */
//     @NotNull
//     EssenceStack drain(int maxDrain, EssenceHandler.EssenceAction action);
//
//     /**
//      * @param resource Maximum amount of essence to be removed from the container
//      * @param action if SIMULATE, the drain will only be simulated
//      * @return EssenceStack representing essence that was removed (or would be, if simulated) from the container
//      */
//     @NotNull
//     EssenceStack drain(EssenceStack resource, EssenceHandler.EssenceAction action);
// }
