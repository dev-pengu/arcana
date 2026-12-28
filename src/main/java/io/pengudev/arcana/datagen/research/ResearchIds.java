package io.pengudev.arcana.datagen.research;

import io.pengudev.arcana.Constants;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResearchIds {

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Knowledge {

        public static final ResourceLocation ASPECT_THEORY = Constants.resource("aspect_theory");
        public static final ResourceLocation ARCANE_CRAFTING = Constants.resource("arcane_crafting");
        public static final ResourceLocation ALCHEMY = Constants.resource("alchemy");
        public static final ResourceLocation ASPECT_CRYSTALLIZATION = Constants.resource("aspect_crystallization");
        public static final ResourceLocation GOGGLES_OF_REVEALING = Constants.resource("goggles_of_revealing");
        public static final ResourceLocation PRIMAL_ASPECTS = Constants.resource("primal_aspects");
        public static final ResourceLocation SINFUL_ASPECTS = Constants.resource("sinful_aspects");
    }
}
