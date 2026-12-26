package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.AspectSlot;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Backdrop;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Slot;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.client.gui.arcanum.ArcanumGuiText;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/** Draws {@link RecipeDisplay}s on recipe pages. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeDisplayRenderer {

    private static final long INGREDIENT_CYCLE_MILLIS = 1500;
    private static final int SLOT_SIZE = 16;
    private static final float AMOUNT_SCALE = 0.75F;

    /** Draws a display, at its scale, with its top left at a point. */
    public static void render(RecipeDisplay display, GuiGraphics graphics, Font font, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(display.scale(), display.scale(), 1);
        renderUnscaled(display, graphics, font, 0, 0);
        graphics.pose().popPose();
    }

    private static void renderUnscaled(RecipeDisplay display, GuiGraphics graphics, Font font, int x, int y) {
        Backdrop backdrop = display.backdrop();
        if (backdrop != null) {
            blit(graphics, backdrop, x, y);
        }
        for (Backdrop overlay : display.overlays()) {
            blit(graphics, overlay, x, y);
        }
        for (Slot slot : display.slots()) {
            ItemStack stack = showing(slot);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, x + slot.x(), y + slot.y());
                graphics.renderItemDecorations(font, stack, x + slot.x(), y + slot.y());
            }
        }
        for (AspectSlot aspect : display.aspects()) {
            renderAspect(graphics, font, aspect, x + aspect.x(), y + aspect.y());
        }
    }

    private static void blit(GuiGraphics graphics, Backdrop picture, int x, int y) {
        graphics.blit(picture.texture(), x + picture.x(), y + picture.y(), picture.u(), picture.v(),
                picture.width(), picture.height());
    }

    /** Draws an aspect's ink icon with its amount in ink, at three quarters size, centred under it. */
    public static void renderAspect(GuiGraphics graphics, Font font, AspectSlot aspect, int x, int y) {
        int size = aspect.size();
        graphics.blit(AspectDisplay.paperIcon(aspect.aspect()), x, y, size, size, 0, 0, AspectSlot.SIZE,
                AspectSlot.SIZE, AspectSlot.SIZE, AspectSlot.SIZE);
        String amount = amount(aspect.amount());
        graphics.pose().pushPose();
        graphics.pose().translate(x + size / 2.0F, y + size + 1, 0);
        graphics.pose().scale(AMOUNT_SCALE, AMOUNT_SCALE, 1);
        graphics.drawString(font, amount, -(font.width(amount) - 1) / 2, 0, PageText.INK_COLOR, false);
        graphics.pose().popPose();
    }

    /** The aspect under the mouse, for a display with its top left at a point, or null. */
    public static @Nullable AspectSlot aspectAt(RecipeDisplay display, int x, int y, double mouseX, double mouseY) {
        double localX = (mouseX - x) / display.scale();
        double localY = (mouseY - y) / display.scale();
        for (AspectSlot aspect : display.aspects()) {
            if (over(aspect, aspect.x(), aspect.y(), localX, localY)) {
                return aspect;
            }
        }
        return null;
    }

    public static void renderAspectTooltip(GuiGraphics graphics, Font font, AspectSlot aspect, int mouseX,
                                           int mouseY) {
        graphics.renderTooltip(font, ArcanumGuiText.ASPECT_AMOUNT.text(AspectDisplay.name(aspect.aspect()),
                amount(aspect.amount())), mouseX, mouseY);
    }

    /** Whether a point is over an aspect drawn with its top left at a point. */
    public static boolean over(AspectSlot aspect, double x, double y, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + aspect.size() && mouseY >= y && mouseY < y + aspect.height();
    }

    private static String amount(float amount) {
        return amount == Math.floor(amount) ? Integer.toString((int) amount) : String.format("%.1f", amount);
    }

    /** The stack under the mouse, for a display with its top left at a point, or an empty stack. */
    public static ItemStack itemAt(RecipeDisplay display, int x, int y, double mouseX, double mouseY) {
        for (Slot slot : display.slots()) {
            double slotX = (mouseX - x) / display.scale() - slot.x();
            double slotY = (mouseY - y) / display.scale() - slot.y();
            if (slotX >= 0 && slotX < SLOT_SIZE && slotY >= 0 && slotY < SLOT_SIZE) {
                return showing(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    /** The stack a slot is showing now: it steps through its stacks over time. */
    private static ItemStack showing(Slot slot) {
        if (slot.stacks().isEmpty()) {
            return ItemStack.EMPTY;
        }
        return slot.stacks().get((int) (Util.getMillis() / INGREDIENT_CYCLE_MILLIS % slot.stacks().size()));
    }
}
