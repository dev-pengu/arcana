package io.pengudev.arcana.client.event;

import io.pengudev.arcana.client.arcanum.RecipeDisplay;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.BiConsumer;

/**
 * Posted on the mod event bus, on the client only, for mods to register how recipes of their own
 * types are drawn on arcanum recipe pages. It is posted once, during client setup.
 *
 * <p>
 * Arcana registers displays for crafting and the cooking types before posting this. Registering a
 * type again replaces its display, so a mod can also restyle another mod's type, or a vanilla one.
 *
 * <pre>{@code
 * &#64;SubscribeEvent
 * public static void registerRecipeDisplays(RegisterRecipeDisplaysEvent event) {
 *     event.register(MyRecipes.RITUAL.get(), (recipe, registries) -> new RecipeDisplay(...));
 * }
 * }</pre>
 */
public class RegisterRecipeDisplaysEvent extends Event implements IModBusEvent {

    private final BiConsumer<RecipeType<?>, RecipeDisplay.Factory<?>> registry;

    @ApiStatus.Internal
    public RegisterRecipeDisplaysEvent(BiConsumer<RecipeType<?>, RecipeDisplay.Factory<?>> registry) {
        this.registry = registry;
    }

    /**
     * Registers the display for a recipe type, replacing any it had.
     *
     * @param type    the recipe type
     * @param factory makes the display for each recipe of that type
     */
    public <T extends Recipe<?>> void register(RecipeType<T> type, RecipeDisplay.Factory<? super T> factory) {
        registry.accept(type, factory);
    }
}
