package io.pengudev.arcana.aspect;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

/**
 * The textures an aspect is drawn with, given when it is
 * {@linkplain io.pengudev.arcana.module.AspectAPI#register registered}. Each is a full texture
 * path, e.g. {@code arcana:textures/aspect/fire.png}.
 *
 * @param icon     the aspect's usual 16x16 icon, in colour: in tooltips, the scanner, the arcanum,
 *                 the research table's list and recipe viewers
 * @param paper    the aspect drawn in ink, 16x16, for parchment: on research notes at the research
 *                 table
 * @param visMeter the aspect's bar in the wand's vis meter; only {@linkplain PrimalAspect primals}
 *                 have one, and {@code null} for any other aspect
 */
public record AspectTextures(ResourceLocation icon, ResourceLocation paper, @Nullable ResourceLocation visMeter) {

    /** The textures of an aspect with no vis meter bar, i.e. any but a primal. */
    public AspectTextures(ResourceLocation icon, ResourceLocation paper) {
        this(icon, paper, null);
    }

    /**
     * The textures laid out as Arcana lays out its own: the icon at
     * {@code <namespace>:textures/aspect/<name>.png} and the paper icon at
     * {@code <namespace>:textures/aspect/paper/paper_<name>.png}. For a primal, add its vis meter
     * bar with {@link #withVisMeter} or use {@link #standardPrimal}.
     *
     * @param namespace the mod id the textures are in, e.g. {@code mymod}
     * @param name      the file name, usually the aspect's id path, e.g. {@code frost}
     */
    public static AspectTextures standard(String namespace, String name) {
        return new AspectTextures(new ResourceLocation(namespace, "textures/aspect/" + name + ".png"),
                new ResourceLocation(namespace, "textures/aspect/paper/paper_" + name + ".png"));
    }

    /**
     * {@link #standard} textures for a primal, with its vis meter bar at
     * {@code <namespace>:textures/gui/hud/wand/vis/<name>.png}.
     */
    public static AspectTextures standardPrimal(String namespace, String name) {
        return standard(namespace, name)
                .withVisMeter(new ResourceLocation(namespace, "textures/gui/hud/wand/vis/" + name + ".png"));
    }

    /** These textures with a vis meter bar, for a primal. */
    public AspectTextures withVisMeter(ResourceLocation visMeter) {
        return new AspectTextures(icon, paper, visMeter);
    }
}
