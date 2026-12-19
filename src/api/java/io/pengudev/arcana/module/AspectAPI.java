package io.pengudev.arcana.module;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectTextures;
import io.pengudev.arcana.aspect.CombinationAspect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * API module for registering and interacting with aspects. Get it from
 * {@code ArcanaAPI.get().aspect()}.
 *
 * <p>
 * Lists of aspects are returned in the order the aspects were registered: the primals first, then
 * each tier of combinations.
 */
public interface AspectAPI {

    /**
     * Looks up a registered aspect by its id.
     *
     * @param id the aspect's id, e.g. {@code arcana:fire}
     * @return the aspect, or {@code null} if no aspect is registered with that id
     */
    @Nullable
    Aspect get(ResourceLocation id);

    /**
     * Looks up the id an aspect was registered with. {@link Aspect#id()} is a shorthand for this.
     *
     * @param aspect the aspect
     * @return the aspect's id, e.g. {@code arcana:fire}, or {@code null} if it isn't registered, as
     *         with {@link Aspect#EMPTY}
     */
    @Nullable
    ResourceLocation getKey(Aspect aspect);

    /**
     * Registers an aspect, with the textures it is drawn with. Aspects can only be registered while
     * mods are loading, and are usually registered from a static field initializer, as Arcana's own
     * are.
     *
     * @param id       the id to register the aspect with, e.g. {@code mymod:frost}
     * @param aspect   the aspect
     * @param textures its icon and paper icon, e.g. {@code AspectTextures.standard("mymod", "frost")};
     *                 a primal also needs its vis meter bar, e.g.
     *                 {@code AspectTextures.standardPrimal("mymod", "aether")}
     * @param <T>      the aspect's type, so the result can be stored in a field of that type
     * @return the aspect that was passed in
     * @throws IllegalStateException if an aspect is already registered with this id, or if mod
     *                               loading has finished
     */
    <T extends Aspect> T register(ResourceLocation id, T aspect, AspectTextures textures);

    /**
     * Returns the textures an aspect was registered with. {@link Aspect#textures()} is a shorthand
     * for this.
     *
     * @return the textures, or {@code null} if the aspect isn't registered, as with
     *         {@link Aspect#EMPTY}
     */
    @Nullable
    AspectTextures getTextures(Aspect aspect);

    /**
     * Returns every registered aspect except primal aspects and sinful
     * {@linkplain CombinationAspect combination aspects} (see {@link CombinationAspect#isSinful()}).
     * The placeholder {@code arcana:empty} and {@code arcana:dummy} aspects are registered as primals,
     * so they are left out too.
     *
     * @return the aspects, in registration order, as a new list that the caller may keep
     */
    Iterable<Aspect> getWithoutPrimalsOrSins();

    /**
     * Returns every registered aspect except the placeholder {@code arcana:empty} and
     * {@code arcana:dummy} aspects.
     *
     * @return the aspects, in registration order, as a new list that the caller may keep
     */
    Iterable<Aspect> getWithoutEmpty();

    /**
     * Finds the combination aspect made from two aspects. The order of the two doesn't matter.
     *
     * @param aspect1 one part
     * @param aspect2 the other part
     * @return the first registered combination of the two parts, or the registered
     *         {@code arcana:empty} aspect if there is none. That is not {@link Aspect#EMPTY}, so
     *         compare against {@code arcana:empty} to check for no result.
     */
    Aspect getCompoundFromParts(Aspect aspect1, Aspect aspect2);

    /**
     * Returns the aspects an item is made of.
     *
     * <p>
     * Values come from the {@code arcana/item_aspects} datapack files. Items without an entry get
     * aspects worked out from their recipes, if that is turned on in the config. On a client, the
     * values are the ones the server last sent.
     *
     * @param stack the item to look up
     * @return the item's aspects, or {@link AspectList#EMPTY} if it has none
     */
    AspectList getAspectsForStack(ItemStack stack);
}
