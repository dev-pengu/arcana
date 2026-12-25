package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectTextures;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.client.research.ClientResearchPoints;
import io.pengudev.arcana.common.item.ScribingText;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * How aspects are shown to the local player: as themselves once discovered, and until then as an
 * unknown aspect, a question mark with no name.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AspectDisplay {

    public static final ResourceLocation UNKNOWN_ICON = Constants.resource("textures/gui/research/unknown_icon.png");

    public static boolean isKnown(Aspect aspect) {
        ResourceLocation id = aspect.id();
        return aspect instanceof PrimalAspect || id != null && ClientResearchPoints.discovered().contains(id);
    }

    /**
     * The aspect's usual icon, as it was registered with, whether or not it is known; the unknown
     * icon for an unregistered aspect.
     */
    public static ResourceLocation texture(Aspect aspect) {
        AspectTextures textures = aspect.textures();
        return textures != null ? textures.icon() : UNKNOWN_ICON;
    }

    /** The aspect drawn in ink for parchment, as it was registered with, whether or not it is known. */
    public static ResourceLocation paperTexture(Aspect aspect) {
        AspectTextures textures = aspect.textures();
        return textures != null ? textures.paper() : UNKNOWN_ICON;
    }

    public static ResourceLocation icon(Aspect aspect) {
        return isKnown(aspect) ? texture(aspect) : UNKNOWN_ICON;
    }

    public static ResourceLocation paperIcon(Aspect aspect) {
        return isKnown(aspect) ? paperTexture(aspect) : UNKNOWN_ICON;
    }

    public static Component name(Aspect aspect) {
        return isKnown(aspect) ? aspect.getDescription() : ScribingText.ASPECT_UNKNOWN.get();
    }
}
