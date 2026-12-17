package io.pengudev.arcana.client.event;

import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.research.arcanum.EntryPage;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

/**
 * Posted on the mod event bus, on the client only, for mods to register how pages of their own
 * types look in the arcanum. It is posted once, during client setup. A page type with no layout is
 * shown as an error message.
 *
 * <p>
 * Arcana registers layouts for its own page types before posting this. Registering a type again
 * replaces its layout, so a mod can also restyle another mod's page type.
 *
 * <pre>{@code
 * 
 * @SubscribeEvent
 * public static void registerPageLayouts(RegisterPageLayoutsEvent event) {
 *     event.register(RitualPage.TYPE, RitualPage.class, page -> List.of(
 *             new PageElement.Title(page.title()),
 *             new PageElement.Image(RITUAL_TEXTURE, 0, 0, 96, 64),
 *             new PageElement.Text(page.text())));
 * }
 * }</pre>
 */
public class RegisterPageLayoutsEvent extends Event implements IModBusEvent {

    /** Where registrations go. */
    @ApiStatus.Internal
    public interface Registry {

        <T extends EntryPage> void register(ResourceLocation type, Class<T> pageClass,
                                            PageLayout<? super T> layout);
    }

    private final Registry registry;

    @ApiStatus.Internal
    public RegisterPageLayoutsEvent(Registry registry) {
        this.registry = registry;
    }

    /**
     * Registers the layout for a page type, replacing any it had.
     *
     * @param type      the page type, as registered with
     *                  {@link io.pengudev.arcana.event.RegisterEntryPageTypesEvent}
     * @param pageClass the class the type's pages are read as; a page of the type that isn't one is
     *                  shown as an error message
     * @param layout    lays out each page of that type
     */
    public <T extends EntryPage> void register(ResourceLocation type, Class<T> pageClass,
                                               PageLayout<? super T> layout) {
        registry.register(type, pageClass, layout);
    }
}
