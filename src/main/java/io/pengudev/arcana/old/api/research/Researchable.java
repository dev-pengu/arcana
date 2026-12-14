package io.pengudev.arcana.old.api.research;

import net.minecraft.resources.ResourceLocation;

@FunctionalInterface
public interface Researchable {
    ResourceLocation getResearchKey();
}
