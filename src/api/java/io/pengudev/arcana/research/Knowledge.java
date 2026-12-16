package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.List;

/**
 * A piece of knowledge a player can unlock, such as how to build an arcane workbench. Research
 * entries in the arcanum are locked until the player has their knowledge.
 *
 * <p>
 * Knowledge is loaded from the {@code arcana/knowledge} folder of datapacks, one file per piece of
 * knowledge, and is reloaded with {@code /reload}. Two instances with the same {@link #id()} are
 * equal, so knowledge kept from before a reload still matches. A player can only unlock it once they
 * have unlocked all of its {@linkplain #preRequisite() prerequisites}.
 *
 * @see io.pengudev.arcana.module.KnowledgeAPI
 */
public interface Knowledge {

    /**
     * Serializes knowledge as its id, e.g. {@code "arcana:basic_infusion"}. Decoding an id that
     * isn't loaded returns an error result.
     */
    Codec<Knowledge> CODEC = ResourceLocation.CODEC.comapFlatMap(
            id -> {
                Knowledge knowledge = ArcanaAPI.get().knowledge().get(id);
                return knowledge != null ? DataResult.success(knowledge) :
                        DataResult.error(() -> "Unknown knowledge: " + id);
            },
            Knowledge::id);

    /** Returns this knowledge's id: the id of the file it was loaded from. */
    ResourceLocation id();

    /**
     * Returns the knowledge a player must already have before they can unlock this.
     *
     * @return the direct prerequisites; theirs are not included
     */
    List<Knowledge> preRequisite();

    /**
     * Returns the aspects it takes to research this knowledge. Unlocking through the API doesn't
     * take them: whatever lets the player research it is expected to charge them.
     */
    AspectList aspects();

    /** Returns how hard this knowledge is to research. Higher is harder. */
    int complexity();

    /** Writes this knowledge in its datapack file format, without its id. */
    JsonObject serialize();
}
