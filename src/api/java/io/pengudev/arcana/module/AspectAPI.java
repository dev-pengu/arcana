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
 *
 * <h2>Aspect data files</h2>
 *
 * What things are made of comes from datapack files, which all have the same format:
 * <ul>
 * <li>{@code data/<namespace>/arcana/item_aspects/*.json}, keyed by item id or item tag;
 * <li>{@code data/<namespace>/arcana/entity_aspects/*.json}, keyed by entity type id or tag;
 * <li>{@code data/<namespace>/arcana/block_aspects/*.json}, keyed by block id or block tag. <b>These
 * are only for blocks with no item form</b>, such as fire, water, lava or a nether portal. Scanning a
 * block that has an item form scans its item, which gets its aspects from the item aspect files, so a
 * block entry for it would never be used: it is ignored, with a warning, and so are such blocks in a
 * tag entry.
 * <li>{@code data/<namespace>/arcana/potion_aspects/*.json}, keyed by potion type id or tag, e.g.
 * {@code minecraft:healing} or {@code minecraft:long_swiftness};
 * <li>{@code data/<namespace>/arcana/enchantment_aspects/*.json}, keyed by enchantment id or tag.
 * An enchantment gives the same aspects at every level.
 * </ul>
 *
 * <p>
 * Potion and enchantment aspects belong to the parts of an item stack: a stack's aspects are its
 * item's plus those of every potion and enchantment it carries; see {@link #getAspectsForStack}.
 *
 * <p>
 * For example, in {@code item_aspects}:
 *
 * <pre>{@code
 * {
 *   "replace": false,
 *   "entries": {
 *     "minecraft:acacia_log":    [ { "aspect": "arcana:tree", "amount": 8 }, { "aspect": "arcana:earth", "amount": 1 } ],
 *     "#minecraft:logs":         [ { "aspect": "arcana:tree", "amount": 8 } ],
 *     "#minecraft:flowers":      [ { "aspect": "arcana:plant", "amount": 2 } ],
 *     "#minecraft:tall_flowers": { "priority": 10, "aspects": [ { "aspect": "arcana:plant", "amount": 4 } ] }
 *   }
 * }
 * }</pre>
 *
 * <p>
 * Keys are ids, or tags when they start with {@code #}. A value is a list of aspects, or an object
 * with {@code aspects} and an optional {@code priority} (default 0). Amounts are rounded up to whole
 * numbers.
 *
 * <p>
 * Each item, entity type, block, potion or enchantment gets its value as follows:
 * <ol>
 * <li><b>An entry for its own id replaces every tag entry.</b> It is used as written, whatever tags
 * the item is in and whatever their priorities, and nothing from those tags is added to it. To give
 * an item its tag's aspects plus more, repeat the tag's aspects in the item's entry. A priority on an
 * id entry is ignored, with a warning.
 * <li>Otherwise, its tag entries count by priority: <b>only the tags with the highest priority are
 * used, and if several tags share that priority, their values are added together.</b> In the example,
 * a sunflower is in both {@code #minecraft:flowers} and {@code #minecraft:tall_flowers}, so it gets
 * only the 4 plant of the higher-priority tall flowers entry, while a poppy gets 2 plant. Had both
 * entries had the same priority, a sunflower would get 6. Tags from other mods can overlap yours, so
 * give a narrower tag a higher priority when it should win.
 * <li>Otherwise, an item gets aspects worked out from the recipes that make it, if that is turned on
 * in the config. An empty list in an entry means "no aspects", and stops this.
 * </ol>
 *
 * <p>
 * The same file in several datapacks is merged from the lowest-priority pack up: a higher pack's
 * entries replace the lower packs' entries for the same keys, or the whole file if it sets
 * {@code "replace": true}. Different files are combined in file-id order, and if two have an entry
 * for the same key, the later file wins. Datapack priority and entry priority are unrelated.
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
     * Returns the aspects an item stack is made of: its item's aspects, plus those of each of its
     * parts, the potion type and enchantments it carries and anything registered
     * {@linkplain io.pengudev.arcana.research.ScanPartProvider scan part providers} add. A potion of
     * healing is {@code minecraft:potion}'s aspects plus {@code minecraft:healing}'s, from the
     * {@code arcana/potion_aspects} files; an enchanted sword is the sword's plus each enchantment's.
     *
     * <p>
     * The item's own aspects
     * come from the {@code arcana/item_aspects} datapack files, as described under
     * "Aspect data files" in {@linkplain AspectAPI this interface's documentation}: an entry for the item replaces
     * every tag
     * entry, and otherwise the highest-priority tag entries count, added together if they tie. Items
     * without any entry get aspects worked out from their recipes, if that is turned on in the
     * config. On a client, the values are the ones the server last sent.
     *
     * @param stack the stack to look up
     * @return the stack's aspects, or {@link AspectList#EMPTY} if it has none
     */
    AspectList getAspectsForStack(ItemStack stack);
}
