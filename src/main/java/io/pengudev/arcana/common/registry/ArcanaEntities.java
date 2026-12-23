package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.client.render.entity.AspectOrbRenderer;
import io.pengudev.arcana.common.entity.AspectOrb;

import net.minecraft.world.entity.MobCategory;

import com.tterrag.registrate.util.entry.EntityEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaEntities {

    /** An orb of vis of one primal aspect. */
    public static final EntityEntry<AspectOrb> ASPECT_ORB = REGISTRATE
            .<AspectOrb>entity("aspect_orb", AspectOrb::new, MobCategory.MISC)
            .properties(builder -> builder.sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(20))
            .renderer(() -> AspectOrbRenderer::new)
            .lang("Aspect Orb")
            .register();

    public static void init() {}
}
