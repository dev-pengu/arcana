package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.module.KnowledgeAPI;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import org.jetbrains.annotations.Nullable;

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
     * Returns the research points it takes to research this knowledge. Every amount is a whole
     * number: a fraction in the file is rounded up when it loads, with a warning. Unlocking through
     * the API doesn't take them: whatever lets the player research it is expected to charge them,
     * e.g. with {@link io.pengudev.arcana.module.ResearchPointsAPI#spend}.
     */
    AspectList aspects();

    /** Returns how hard this knowledge is to research. Higher is harder. */
    int complexity();

    /** Returns how a player comes to unlock this knowledge. */
    UnlockMethod unlockMethod();

    /**
     * Returns whether this is a milestone: knowledge that unlocks a core mechanic, a new tab or a
     * significant step in progression. The arcanum marks milestones with a spiked frame.
     */
    boolean milestone();

    /**
     * Returns whether this knowledge stays out of reach until the player does something in the
     * world, such as scanning a particular item, block or mob. The arcanum draws it in beige.
     *
     * <p>
     * The trigger only gates the research: once it has been met, the knowledge is still unlocked
     * through its {@link #unlockMethod()}, e.g. researched or purchased. {@link
     * UnlockMethod#AUTOMATIC automatic} knowledge has nothing to research, so meeting the trigger
     * unlocks it straight away. Triggers themselves aren't implemented yet: for now this only
     * changes how it is drawn.
     */
    // TODO: when triggers are built, replace this with an optional KnowledgeTrigger definition (e.g.
    // "trigger": {"type": "arcana:scan", "target": "minecraft:amethyst_shard"}) backed by a registry of
    // trigger types, keeping triggered() as trigger() != null. Meeting the trigger makes RESEARCH and
    // PURCHASE knowledge available to research or buy; AUTOMATIC knowledge unlocks on the spot.
    boolean triggered();

    /** Writes this knowledge in its datapack file format, without its id. */
    JsonObject serialize();

    /**
     * How knowledge is unlocked. Each has its own frame in the arcanum.
     *
     * <p>
     * None of these are built yet: for now knowledge is only unlocked through {@link KnowledgeAPI}
     * and commands, whatever its method.
     */
    enum UnlockMethod {

        /**
         * Free: unlocked as soon as its prerequisites are, with no research. Also for pages on core
         * mechanics. Drawn with a circle. If it is {@linkplain #triggered() triggered}, it unlocks
         * as soon as the trigger is met, drawn with a beige circle.
         */
        AUTOMATIC("automatic"),
        /**
         * Standard research: the player crafts research notes and solves the aspect-linking puzzle.
         * Drawn with a square.
         */
        RESEARCH("research"),
        /** Secondary research, bought outright with research points. Drawn with a hexagon. */
        PURCHASE("purchase");

        private final String serializedName;

        UnlockMethod(String serializedName) {
            this.serializedName = serializedName;
        }

        /** Returns the name used in datapack files. */
        public String serializedName() {
            return serializedName;
        }

        /** Returns the method with this datapack name, or null if there is none. */
        public static @Nullable UnlockMethod byName(String name) {
            for (UnlockMethod method : values()) {
                if (method.serializedName.equals(name)) {
                    return method;
                }
            }
            return null;
        }
    }
}
