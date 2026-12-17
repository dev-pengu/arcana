package io.pengudev.arcana.event;

import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.BiConsumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register their own
 * {@linkplain KnowledgeTrigger knowledge trigger} types. It is posted once, during common setup,
 * before any datapack is loaded.
 *
 * <pre>{@code
 * 
 * @SubscribeEvent
 * public static void registerTriggerTypes(RegisterKnowledgeTriggerTypesEvent event) {
 *     event.register(new ResourceLocation("mymod", "visit_dimension"), VisitDimensionTrigger::read);
 * }
 * }</pre>
 */
public class RegisterKnowledgeTriggerTypesEvent extends Event implements IModBusEvent {

    private final BiConsumer<ResourceLocation, KnowledgeTrigger.Reader> registry;

    @ApiStatus.Internal
    public RegisterKnowledgeTriggerTypesEvent(BiConsumer<ResourceLocation, KnowledgeTrigger.Reader> registry) {
        this.registry = registry;
    }

    /**
     * Registers a trigger type.
     *
     * @param type   the id triggers of this type give as their {@code "type"}, e.g.
     *               {@code mymod:visit_dimension}
     * @param reader reads triggers of this type
     * @throws IllegalStateException if a trigger type is already registered with that id
     */
    public void register(ResourceLocation type, KnowledgeTrigger.Reader reader) {
        registry.accept(type, reader);
    }
}
