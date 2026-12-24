package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.module.KnowledgeAPI;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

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
     * Returns what the player has to do in the world before they can unlock this knowledge, such as
     * scanning a particular item, block or mob, or null if nothing. The arcanum draws triggered
     * knowledge in beige.
     *
     * <p>
     * The trigger only gates the knowledge: once it has been met, the knowledge is still unlocked
     * through its {@link #unlockMethod()}, e.g. researched or purchased.
     * {@link UnlockMethod#AUTOMATIC Automatic} knowledge has nothing to research, so meeting the
     * trigger unlocks it straight away, once its prerequisites are unlocked too.
     *
     * @see io.pengudev.arcana.module.KnowledgeAPI#isTriggerMet
     */
    @Nullable
    KnowledgeTrigger trigger();

    /** Returns whether this knowledge has a {@linkplain #trigger() trigger}. */
    default boolean triggered() {
        return trigger() != null;
    }

    /**
     * Returns the corruption a player gains when they unlock this knowledge, by kind; empty if none.
     * Knowledge that gives any is {@linkplain #forbidden() forbidden}.
     */
    default Map<CorruptionType, Integer> corruption() {
        return Map.of();
    }

    /**
     * Returns whether this is forbidden knowledge: unlocking it gives {@linkplain #corruption()
     * corruption}. The arcanum marks it and warns before it is researched.
     */
    default boolean forbidden() {
        return !corruption().isEmpty();
    }

    /** Returns what this knowledge unlocks for the players who have it, in file order; empty if nothing. */
    default List<KnowledgeUnlock> unlocks() {
        return List.of();
    }

    /**
     * Returns the ids of what this knowledge unlocks of one type, e.g. the device effects for
     * {@link KnowledgeUnlock#DEVICE_EFFECT}.
     */
    default List<ResourceLocation> unlocks(ResourceLocation type) {
        return unlocks().stream().filter(unlock -> unlock.type().equals(type)).map(KnowledgeUnlock::id).toList();
    }

    /** Writes this knowledge in its datapack file format, without its id. */
    JsonObject serialize();

    /**
     * How knowledge is unlocked. Each has its own frame in the arcanum.
     */
    enum UnlockMethod {

        /**
         * Free: unlocked as soon as its prerequisites are, with no research; knowledge with no
         * prerequisites is unlocked for every player straight away. Also for pages on core mechanics.
         * Drawn with a circle. If it is {@linkplain #triggered() triggered}, it waits for the trigger
         * too, drawn with a beige circle.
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
