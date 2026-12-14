// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence.capability;
//
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.essence.EssenceStack;
// import net.minecraftforge.common.capabilities.AutoRegisterCapability;
// import org.jetbrains.annotations.NotNull;
// import org.jetbrains.annotations.Nullable;
//
// /**
//  * Implement this interface as a capability which should handle essences, generally storing them in one or
//  * more internal {@link io.pengudev.arcana.api.essence.EssenceContainer} objects.
//  */
// @AutoRegisterCapability
// public interface EssenceHandler {
//     enum EssenceAction {
//         EXECUTE, SIMULATE;
//
//         public boolean execute() { return this == EXECUTE; }
//         public boolean simulate() { return this == SIMULATE; }
//     }
//
//     /**
//      * Returns the number of essence storage units ("containers") available
//      * @return The number of tanks available
//      */
//     int getContainers();
//
//     /**
//      * Returns the EssenceStack in a given container.
//      *
//      * <p>
//      *     <strong>IMPORTANT:</strong> This EssenceStack <em>MUST NOT</em> be modified. This method is not for altering
//      *     internal contents. Any implementers who are able to detect modifications should throw an exception.
//      * </p>
//      *
//      * @param containerIndex Container to query
//      * @return EssenceStack in a given tank. null if the container is empty.
//      */
//     @Nullable
//     EssenceStack getEssenceInTank(int containerIndex);
//
//     /**
//      * Retrieves the max essence amount for a given tank
//      * @param containerIndex Container to query
//      * @return The maximum fluid amount held by the tank
//      */
//     int getContainerCapacity(int containerIndex);
//
//     /**
//      * This function is a way to determine which essences can exist inside a given handler. General purpose containers
//      * will basically always return TRUE for this
//      * @param containerIndex Container to query for validity
//      * @param stack Stack to test with for validity
//      * @return TRUE if the container can hold the EssenceStack, not considering the current state.
//      */
//     boolean isEssenceValid(int containerIndex, @NotNull EssenceStack stack);
//
//     /**
//      * Fills essence into internal containers, distribution is left entirely to the EssenceHandler
//      * @param resource EssenceStack representing the Essence and max amount of essence to be filled
//      * @param action if SIMULATE, fill will only be simulated
//      * @return Amount of resource that was (or would have been, if simulated) filled.
//      */
//     int fill(EssenceStack resource, EssenceAction action);
//
//     /**
//      * Drains essence out of internal containers, distribution is left entirely to the EssenceHandler.
//      * @param resource EssenceStack representing the Essence and max amount of essence to be drained
//      * @param action if SIMULATE, drain will only be simulated
//      * @return EssenceStack representing the Essence and amount that was (or would have been, if simulated) drained.
//      */
//     @NotNull
//     EssenceStack drain(EssenceStack resource, EssenceAction action);
//
//     /**
//      * Drains essence out of internal containers, distribution is left entirely to the EssenceHandler.
//      * <p>
//      * This method is not Essence-sensitive
//      * @param maxDrain Maximum amount of essence to drain
//      * @param action if SIMULATE, drain wil only be simulated
//      * @return EssenceStack representing the Essence and amount that was (or would have been, if simulated) drained.
//      */
//     @NotNull
//     EssenceStack drain(int maxDrain, EssenceAction action);
//
// }
