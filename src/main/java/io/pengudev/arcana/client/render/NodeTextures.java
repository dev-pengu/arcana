package io.pengudev.arcana.client.render;

import io.pengudev.arcana.ArcanaMod;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.io.InputStream;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The animation of node textures. They aren't on an atlas, so the game doesn't animate them: each is a
 * vertical strip of square frames, and the frame to draw is picked here. The frame time comes from the
 * texture's {@code .mcmeta}, which may be fractional, and is 2 ticks without one. Cleared on resource reload.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeTextures {

    public record Animation(int frames, float frameTime) {

        public float[] frameV(float ticks, int offset) {
            int frame = Math.floorMod((int) (ticks / frameTime) + offset, frames);
            return new float[] { (float) frame / frames, (float) (frame + 1) / frames };
        }
    }

    private static final Animation STILL = new Animation(1, 1);
    private static final float DEFAULT_FRAME_TIME = 2;
    private static final Map<ResourceLocation, Animation> ANIMATIONS = new HashMap<>();

    public static Animation animation(ResourceLocation texture) {
        return ANIMATIONS.computeIfAbsent(texture, NodeTextures::read);
    }

    public static void clear() {
        ANIMATIONS.clear();
    }

    private static Animation read(ResourceLocation texture) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) {
            return STILL;
        }
        try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
            int frames = Math.max(1, image.getHeight() / Math.max(1, image.getWidth()));
            return new Animation(frames, frameTime(texture));
        } catch (Exception e) {
            ArcanaMod.log().error("Couldn't read node texture {}", texture, e);
            return STILL;
        }
    }

    private static float frameTime(ResourceLocation texture) {
        ResourceLocation meta = texture.withPath(texture.getPath() + ".mcmeta");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(meta);
        if (resource.isEmpty()) {
            return DEFAULT_FRAME_TIME;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject animation = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animation");
            if (animation != null && animation.has("frametime")) {
                return Math.max(0.1F, animation.get("frametime").getAsFloat());
            }
        } catch (Exception e) {
            ArcanaMod.log().error("Couldn't read node texture animation {}", meta, e);
        }
        return DEFAULT_FRAME_TIME;
    }
}
