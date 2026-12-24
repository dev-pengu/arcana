package io.pengudev.arcana.node;

import io.pengudev.arcana.ArcanaAPI;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/**
 * A kind of {@link AuraNode}: normal, eldritch, tainted, pure, hungry, unstable, or one an addon registers.
 * The type decides which aspects a node is likely to have (through the {@code arcana/node_aspects}
 * datapack files), the texture it is drawn with, the sound its nodes hum with, and what its nodes do each tick
 * ({@link NodeBehaviour}), and how often it generates ({@link Generation}).
 *
 * <p>
 * Types are compared by id. Get the built-in ones and any an addon registers from
 * {@link io.pengudev.arcana.module.NodeAPI}.
 */
public class NodeType {

    /** The hum of an ordinary node, which types play unless they give their own. */
    public static final ResourceLocation DEFAULT_AMBIENT_SOUND = ResourceLocation.fromNamespaceAndPath(
            ArcanaAPI.MOD_ID, "arcananodes");

    private final ResourceLocation id;
    private final ResourceLocation texture;
    private final int color;
    private final ResourceLocation ambientSound;
    private final NodeBehaviour behaviour;
    private final Generation generation;

    /** A type whose core is drawn white. */
    public NodeType(ResourceLocation id, ResourceLocation texture) {
        this(id, texture, 0xFFFFFF);
    }

    /**
     * @param id      the type's id, e.g. {@code arcana:eldritch}
     * @param texture the node's animated texture, a vertical strip of square frames drawn in white so it can
     *                be tinted, e.g. {@code arcana:textures/node/eldritch_node.png}. A {@code .mcmeta} beside it
     *                may set the {@code "frametime"} in ticks, as for block textures.
     * @param color   the RGB color the node's core is tinted, e.g. {@code 0x5a2a6e}
     */
    public NodeType(ResourceLocation id, ResourceLocation texture, int color) {
        this(id, texture, color, NodeBehaviour.NONE);
    }

    /**
     * @param id        the type's id, e.g. {@code arcana:hungry}
     * @param texture   the node's animated texture, as for {@link #NodeType(ResourceLocation, ResourceLocation, int)}
     * @param color     the RGB color the node's core is tinted
     * @param behaviour what its nodes do each tick
     */
    public NodeType(ResourceLocation id, ResourceLocation texture, int color, NodeBehaviour behaviour) {
        this(id, texture, color, DEFAULT_AMBIENT_SOUND, behaviour);
    }

    /**
     * @param id           the type's id, e.g. {@code arcana:hungry}
     * @param texture      the node's animated texture, as for
     *                     {@link #NodeType(ResourceLocation, ResourceLocation, int)}
     * @param color        the RGB color the node's core is tinted
     * @param ambientSound the id of the sound event its nodes hum with, played on a loop near the node, e.g.
     *                     {@code arcana:arcana_hunger_node}. Give it {@code "stream": true} in
     *                     {@code sounds.json}, and make it mono so it fades with distance.
     * @param behaviour    what its nodes do each tick
     */
    public NodeType(ResourceLocation id, ResourceLocation texture, int color, ResourceLocation ambientSound,
                    NodeBehaviour behaviour) {
        this(id, texture, color, ambientSound, behaviour, Generation.NONE);
    }

    /**
     * @param id           the type's id, e.g. {@code arcana:hungry}
     * @param texture      the node's animated texture, as for
     *                     {@link #NodeType(ResourceLocation, ResourceLocation, int)}
     * @param color        the RGB color the node's core is tinted
     * @param ambientSound the id of the sound event its nodes hum with, as for
     *                     {@link #NodeType(ResourceLocation, ResourceLocation, int, ResourceLocation, NodeBehaviour)}
     * @param behaviour    what its nodes do each tick
     * @param generation   how often it generates in the world
     */
    public NodeType(ResourceLocation id, ResourceLocation texture, int color, ResourceLocation ambientSound,
                    NodeBehaviour behaviour, Generation generation) {
        this.id = Objects.requireNonNull(id, "id");
        this.texture = Objects.requireNonNull(texture, "texture");
        this.color = color & 0xFFFFFF;
        this.ambientSound = Objects.requireNonNull(ambientSound, "ambientSound");
        this.behaviour = Objects.requireNonNull(behaviour, "behaviour");
        this.generation = Objects.requireNonNull(generation, "generation");
    }

    /** Returns the type's id, e.g. {@code arcana:eldritch}. */
    public ResourceLocation id() {
        return id;
    }

    /** Returns the node's animated texture. */
    public ResourceLocation texture() {
        return texture;
    }

    /** Returns the RGB color the node's core is tinted. */
    public int color() {
        return color;
    }

    /** Returns the id of the sound event the type's nodes hum with. */
    public ResourceLocation ambientSound() {
        return ambientSound;
    }

    /** Returns what nodes of the type do each tick, {@link NodeBehaviour#NONE} if nothing extra. */
    public NodeBehaviour behaviour() {
        return behaviour;
    }

    /** Returns how often the type generates in the world. */
    public Generation generation() {
        return generation;
    }

    /** Returns the translation key of the type's name, e.g. {@code arcana.node.type.arcana.eldritch}. */
    public String translationKey() {
        return "arcana.node.type." + id.getNamespace() + "." + id.getPath();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof NodeType other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id.toString();
    }

    /**
     * How often a type generates. Each generated node first rolls whether it is special (by default 1 in 60,
     * set by the {@code arcana:aura_node} configured feature). It then picks a type from that pool, the
     * {@linkplain #special() special} types or the rest, by their {@linkplain #weight() weights}. A type with
     * weight 0 never generates this way, though a biome override in the configured feature can still turn a
     * node into it. A node that rolls a {@linkplain #protectedFromOverrides() protected} type keeps it whatever
     * the biome overrides say.
     *
     * @param special                whether the type is in the special pool rather than the ordinary one
     * @param weight                 its weight within its pool, 0 or more
     * @param protectedFromOverrides whether biome overrides leave nodes that rolled this type alone
     */
    public record Generation(boolean special, int weight, boolean protectedFromOverrides) {

        /** Never generates by chance. The default for types that give no generation. */
        public static final Generation NONE = new Generation(false, 0, false);

        public Generation {
            if (weight < 0) {
                throw new IllegalArgumentException("Node type generation weight must be 0 or more, got " + weight);
            }
        }

        /** A type in the ordinary pool with the given weight. */
        public static Generation ordinary(int weight) {
            return new Generation(false, weight, false);
        }

        /** A type in the special pool with the given weight. */
        public static Generation special(int weight) {
            return new Generation(true, weight, false);
        }

        /** Returns this generation, but with biome overrides never replacing nodes that rolled the type. */
        public Generation protect() {
            return new Generation(special, weight, true);
        }
    }
}
