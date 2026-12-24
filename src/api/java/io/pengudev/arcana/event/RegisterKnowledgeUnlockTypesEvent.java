package io.pengudev.arcana.event;

import io.pengudev.arcana.research.KnowledgeUnlock;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.BiConsumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register their own
 * {@linkplain KnowledgeUnlock knowledge unlock} types. It is posted once, during common setup, before any
 * datapack is loaded.
 *
 * <pre>{@code
 * 
 * @SubscribeEvent
 * public static void registerUnlockTypes(RegisterKnowledgeUnlockTypesEvent event) {
 *     event.register(new ResourceLocation("mymod", "spell"), id -> MySpells.get(id) != null);
 * }
 * }</pre>
 */
public class RegisterKnowledgeUnlockTypesEvent extends Event implements IModBusEvent {

    private final BiConsumer<ResourceLocation, KnowledgeUnlock.Type> registry;

    @ApiStatus.Internal
    public RegisterKnowledgeUnlockTypesEvent(BiConsumer<ResourceLocation, KnowledgeUnlock.Type> registry) {
        this.registry = registry;
    }

    /**
     * Registers an unlock type.
     *
     * @param type the id unlocks of this type give as their {@code "type"}, e.g. {@code mymod:spell}
     * @param kind checks the ids unlocks of this type name
     * @throws IllegalStateException if an unlock type is already registered with that id
     */
    public void register(ResourceLocation type, KnowledgeUnlock.Type kind) {
        registry.accept(type, kind);
    }
}
