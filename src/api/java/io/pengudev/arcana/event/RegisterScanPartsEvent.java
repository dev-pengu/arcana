package io.pengudev.arcana.event;

import io.pengudev.arcana.research.ScanPartProvider;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register
 * {@linkplain ScanPartProvider scan part providers}. It is posted once, during common setup.
 *
 * <pre>{@code
 * 
 * @SubscribeEvent
 * public static void registerScanParts(RegisterScanPartsEvent event) {
 *     event.register((stack, parts) -> {
 *         if (stack.getItem() instanceof SpawnEggItem egg) {
 *             parts.accept(ScanTarget.of(egg.getType(stack.getTag())));
 *         }
 *     });
 * }
 * }</pre>
 */
public class RegisterScanPartsEvent extends Event implements IModBusEvent {

    private final Consumer<ScanPartProvider> registry;

    @ApiStatus.Internal
    public RegisterScanPartsEvent(Consumer<ScanPartProvider> registry) {
        this.registry = registry;
    }

    /** Registers a provider. Providers are asked in the order they were registered, after Arcana's own. */
    public void register(ScanPartProvider provider) {
        registry.accept(provider);
    }
}
