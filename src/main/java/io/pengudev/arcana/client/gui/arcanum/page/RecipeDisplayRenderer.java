package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Backdrop;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.Slot;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Draws {@link RecipeDisplay}s on recipe pages. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeDisplayRenderer {

    private static final long INGREDIENT_CYCLE_MILLIS = 1500;
    private static final int SLOT_SIZE = 16;

    /** Draws a display with its top left at a point. */
    public static void render(RecipeDisplay display, GuiGraphics graphics, Font font, int x, int y) {
        Backdrop backdrop = display.backdrop();
        if (backdrop != null) {
            graphics.blit(backdrop.texture(), x + backdrop.x(), y + backdrop.y(), backdrop.u(), backdrop.v(),
                    backdrop.width(), backdrop.height());
        }
        for (Slot slot : display.slots()) {
            ItemStack stack = showing(slot);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, x + slot.x(), y + slot.y());
                graphics.renderItemDecorations(font, stack, x + slot.x(), y + slot.y());
            }
        }
    }

    /** The stack under the mouse, for a display with its top left at a point, or an empty stack. */
    public static ItemStack itemAt(RecipeDisplay display, int x, int y, double mouseX, double mouseY) {
        for (Slot slot : display.slots()) {
            double slotX = mouseX - x - slot.x();
            double slotY = mouseY - y - slot.y();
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
