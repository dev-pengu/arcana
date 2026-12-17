package io.pengudev.arcana.event;

import io.pengudev.arcana.research.arcanum.EntryPageType;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.BiConsumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register their own
 * arcanum page types. It is posted once, during common setup, before any datapack is loaded.
 *
 * <p>
 * A page type only reads pages: to draw its pages in the arcanum, a mod also needs a layout for
 * them on the client.
 *
 * <pre>{@code
 * 
 * @SubscribeEvent
 * public static void registerPageTypes(RegisterEntryPageTypesEvent event) {
 *     event.register(new ResourceLocation("mymod", "ritual"), RitualPage::read);
 * }
 * }</pre>
 */
public class RegisterEntryPageTypesEvent extends Event implements IModBusEvent {

    private final BiConsumer<ResourceLocation, EntryPageType> registry;

    @ApiStatus.Internal
    public RegisterEntryPageTypesEvent(BiConsumer<ResourceLocation, EntryPageType> registry) {
        this.registry = registry;
    }

    /**
     * Registers a page type.
     *
     * @param type   the id pages of this type give as their {@code "type"}, e.g.
     *               {@code mymod:ritual}
     * @param reader reads pages of this type
     * @throws IllegalStateException if a page type is already registered with that id
     */
    public void register(ResourceLocation type, EntryPageType reader) {
        registry.accept(type, reader);
    }
}
