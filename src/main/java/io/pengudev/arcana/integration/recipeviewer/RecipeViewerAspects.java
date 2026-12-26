package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRegistries;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * How aspects look in the recipe viewers, the same for JEI, REI and EMI.
 *
 * <p>
 * Aspects the player hasn't discovered are hidden: left out of each viewer's list, and drawn in recipes
 * as the unknown aspect icon, named only as an unknown aspect, as the arcanum and goggles show them. Each viewer's
 * plugin registers how to refresh
 * its list with {@link #onDiscoveriesChanged}, which runs when the player discovers or forgets
 * aspects.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeViewerAspects {

    private static final List<Runnable> REFRESHERS = new CopyOnWriteArrayList<>();

    /** Width and height, in pixels, of an aspect icon. */
    public static final int SIZE = 16;

    /**
     * Returns the stack whose icon stands for the "Aspect Sources" category. A primal, which every
     * player knows, so the icon is never hidden as undiscovered.
     */
    public static AspectStack categoryIcon() {
        return new AspectStack(ArcanaAspects.ORDER, 1);
    }

    /** Formats an aspect amount: whole numbers without decimals, anything else to one decimal place. */
    public static String formatAmount(float amount) {
        return amount == Math.floor(amount) ? Integer.toString((int) amount) :
                String.format(Locale.ROOT, "%.1f", amount);
    }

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

    /** Whether the player has discovered the aspect, so that the viewers show it. */
    public static boolean isShown(Aspect aspect) {
        return AspectDisplay.isKnown(aspect);
    }

    /** Returns the stacks of {@link #stacks()} whose aspects aren't discovered, to hide from a viewer's list. */
    public static List<AspectStack> hiddenStacks() {
        return stacks().stream().filter(stack -> !isShown(stack.getAspect())).toList();
    }

    /** Adds what to run, on the client's main thread, when the player discovers or forgets aspects. */
    public static void onDiscoveriesChanged(Runnable refresher) {
        REFRESHERS.add(refresher);
    }

    /** Refreshes every viewer's list, after the player discovered or forgot aspects. */
    public static void refresh() {
        for (Runnable refresher : REFRESHERS) {
            try {
                refresher.run();
            } catch (RuntimeException e) {
                ArcanaMod.log().warn("Failed to refresh a recipe viewer's aspects", e);
            }
        }
    }

    /** Returns the icon of an aspect, e.g. {@code arcana:textures/aspect/fire.png}. */
    public static ResourceLocation texture(Aspect aspect) {
        return AspectDisplay.texture(aspect);
    }

    /**
     * Draws an aspect's icon with its top-left corner at {@code x}, {@code y}: the unknown aspect icon if it is
     * hidden.
     */
    public static void render(GuiGraphics graphics, Aspect aspect, int x, int y) {
        graphics.blit(AspectDisplay.icon(aspect), x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
    }

    /**
     * Returns an aspect's tooltip: its name, or that it's unknown if it is hidden, then a line marking it as an
     * aspect.
     */
    public static List<Component> tooltip(Aspect aspect) {
        return List.of(
                AspectDisplay.name(aspect),
                RecipeViewerText.ASPECT.text().withStyle(ChatFormatting.GRAY));
    }
}
