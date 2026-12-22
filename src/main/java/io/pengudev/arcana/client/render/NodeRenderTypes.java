package io.pengudev.arcana.client.render;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import java.util.HashMap;
import java.util.Map;

/**
 * Render types for aura nodes: a texture drawn full bright with no lighting, no culling and no depth
 * writes, so layers stack.
 */
public final class NodeRenderTypes extends RenderType {

    private static final Map<ResourceLocation, RenderType> GLOWING = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> DARK = new HashMap<>();

    @SuppressWarnings("DataFlowIssue")
    private NodeRenderTypes() {
        super(null, null, null, 0, false, false, null, null);
    }

    /** Additive: for light colors. */
    public static RenderType glowing(ResourceLocation texture) {
        return GLOWING.computeIfAbsent(texture, t -> create("arcana_node_glowing", t, LIGHTNING_TRANSPARENCY));
    }

    /** Translucent: for dark colors. */
    public static RenderType dark(ResourceLocation texture) {
        return DARK.computeIfAbsent(texture, t -> create("arcana_node_dark", t, TRANSLUCENT_TRANSPARENCY));
    }

    private static RenderType create(String name, ResourceLocation texture, TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 256, false,
                true, CompositeState.builder()
                        .setShaderState(POSITION_COLOR_TEX_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(transparency)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .createCompositeState(false));
    }
}
