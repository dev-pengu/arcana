package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.AspectList;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One entry in an aspect datapack file: a value, and the priority it has over other tag entries.
 *
 * <p>
 * Written either as a plain list of aspects, which has priority 0:
 *
 * <pre>{@code
 * "#minecraft:flowers": [ { "aspect": "arcana:plant", "amount": 2 } ]
 * }</pre>
 *
 * or as an object with a priority:
 *
 * <pre>{@code
 * "#minecraft:tall_flowers": { "priority": 10, "aspects": [ { "aspect": "arcana:plant", "amount": 4 } ] }
 * }</pre>
 *
 * <p>
 * Priority only matters between tag entries. For each item (or entity type, or block) in several
 * tagged groups, only the tags with the highest priority count, and if several share it their values
 * are added together. An entry for the item itself always replaces every tag entry, whatever their
 * priority, so a priority on an item entry is ignored.
 *
 * @param aspects  the value
 * @param priority how this entry ranks against other tag entries; higher wins
 */
public record AspectEntry(AspectList aspects, int priority) {

    public static final int DEFAULT_PRIORITY = 0;

    private static final Codec<AspectEntry> OBJECT_CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    AspectList.CODEC.fieldOf("aspects").forGetter(AspectEntry::aspects),
                    Codec.INT.optionalFieldOf("priority", DEFAULT_PRIORITY).forGetter(AspectEntry::priority))
                    .apply(instance, AspectEntry::new));

    public static final Codec<AspectEntry> CODEC = Codec.either(AspectList.CODEC, OBJECT_CODEC).xmap(
            either -> either.map(AspectEntry::of, entry -> entry),
            entry -> entry.priority == DEFAULT_PRIORITY ? Either.left(entry.aspects) : Either.right(entry));

    public static AspectEntry of(AspectList aspects) {
        return new AspectEntry(aspects, DEFAULT_PRIORITY);
    }

    public AspectEntry withAspects(AspectList newAspects) {
        return new AspectEntry(newAspects, priority);
    }
}
