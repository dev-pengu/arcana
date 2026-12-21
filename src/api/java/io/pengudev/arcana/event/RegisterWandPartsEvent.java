package io.pengudev.arcana.event;

import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.Focus;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register the parts casting
 * devices are made from: {@linkplain Cap caps}, {@linkplain Core cores} and {@linkplain Focus foci}. It is
 * posted once, during common setup.
 *
 * <pre>{@code
 * 
 * public static final Core ROWAN = new Core(new ResourceLocation("mymod", "rowan"), 1, 40, 3);
 *
 * @SubscribeEvent
 * public static void registerWandParts(RegisterWandPartsEvent event) {
 *     event.register(ROWAN);
 * }
 * }</pre>
 */
public class RegisterWandPartsEvent extends Event implements IModBusEvent {

    private final Consumer<Cap> caps;
    private final Consumer<Core> cores;
    private final Consumer<Focus> foci;

    @ApiStatus.Internal
    public RegisterWandPartsEvent(Consumer<Cap> caps, Consumer<Core> cores, Consumer<Focus> foci) {
        this.caps = caps;
        this.cores = cores;
        this.foci = foci;
    }

    /**
     * Registers a cap.
     *
     * @throws IllegalStateException if a cap is already registered with its id
     */
    public void register(Cap cap) {
        caps.accept(cap);
    }

    /**
     * Registers a core.
     *
     * @throws IllegalStateException if a core is already registered with its id
     */
    public void register(Core core) {
        cores.accept(core);
    }

    /**
     * Registers a focus.
     *
     * @throws IllegalStateException if a focus is already registered with its id
     */
    public void register(Focus focus) {
        foci.accept(focus);
    }
}
