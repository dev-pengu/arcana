package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** How aspects look in the recipe viewers, the same for JEI, REI and EMI. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeViewerAspects {

  /** Width and height, in pixels, of an aspect icon. */
  public static final int SIZE = 16;

  /**
   * Returns a stack of 1 of every aspect to list in a recipe viewer, in registration order.
   * Leaves out the empty and dummy aspects, which are placeholders rather than real aspects.
   */
  public static List<AspectStack> stacks() {
    return ArcanaRegistries.ASPECTS.values().stream()
        .filter(aspect -> aspect != ArcanaAspects.EMPTY && aspect != ArcanaAspects.DUMMY)
        .map(aspect -> new AspectStack(aspect, 1))
        .toList();
  }

  /** Returns the icon of an aspect, e.g. {@code arcana:textures/aspect/fire.png}. */
  public static ResourceLocation texture(Aspect aspect) {
    ResourceLocation id = aspect.id();
    return Constants.resource("textures/aspect/" + (id == null ? "empty" : id.getPath()) + ".png");
  }

  /** Draws an aspect's icon with its top-left corner at {@code x}, {@code y}. */
  public static void render(GuiGraphics graphics, Aspect aspect, int x, int y) {
    graphics.blit(texture(aspect), x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
  }

  /** Returns an aspect's tooltip: its name, then a line marking it as an aspect. */
  public static List<Component> tooltip(Aspect aspect) {
    return List.of(
        aspect.getDescription(),
        RecipeViewerText.ASPECT.text().withStyle(ChatFormatting.GRAY));
  }
}
