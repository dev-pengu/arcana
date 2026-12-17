package io.pengudev.arcana.common.aspect.item;

import io.pengudev.arcana.aspect.AspectList;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

/**
 * One {@code data/<namespace>/arcana/item_aspects/*.json} file. Entity aspect files, in
 * {@code arcana/entity_aspects}, use the same format with entity type ids and tags as keys.
 *
 * <pre>{@code
 * {
 *   "replace": false,
 *   "entries": {
 *     "minecraft:iron_ingot": [ { "aspect": "arcana:metal", "amount": 8 } ],
 *     "#minecraft:logs":      [ { "aspect": "arcana:tree", "amount": 8 } ]
 *   }
 * }
 * }</pre>
 *
 * @param replace whether this file replaces the same file from lower-priority datapacks, instead of
 *                adding to it
 * @param entries aspects by item id, or by item tag when the key starts with {@code #}. An empty
 *                list means the item has no aspects and none should be worked out from its recipes.
 *                Amounts are rounded up to whole numbers when they load.
 */
public record ItemAspectFile(boolean replace, Map<String, AspectList> entries) {

    /** The folder under {@code data/<namespace>/} that the files are read from. */
    public static final String DIRECTORY = "arcana/item_aspects";

    public static final Codec<ItemAspectFile> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.BOOL.optionalFieldOf("replace", false).forGetter(ItemAspectFile::replace),
                    Codec.unboundedMap(Codec.STRING, AspectList.CODEC).fieldOf("entries")
                            .forGetter(ItemAspectFile::entries))
                    .apply(instance, ItemAspectFile::new));
}
