package io.pengudev.arcana.client.toast;

import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class StudyToast implements Toast {

    private static final long DISPLAY_MILLIS = 5000;
    private static final int HEIGHT = 32;
    private static final int ICON_X = 8;
    private static final int TEXT_X = 30;
    private static final int PADDING = 10;
    private static final int MIN_WIDTH = 160;
    private static final int TEXT_COLOR = 0xFFD8B6FF;

    private long shownSince;
    private boolean changed = true;

    public static void show() {
        ToastComponent toasts = Minecraft.getInstance().getToasts();
        StudyToast showing = toasts.getToast(StudyToast.class, NO_TOKEN);
        if (showing != null) {
            showing.changed = true;
        } else {
            toasts.addToast(new StudyToast());
        }
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long timeSinceLastVisible) {
        if (changed) {
            shownSince = timeSinceLastVisible;
            changed = false;
        }
        Font font = toasts.getMinecraft().font;
        ToastBackground.draw(graphics, width(), height());
        graphics.renderFakeItem(new ItemStack(ArcanaItems.ARCANUM.get()), ICON_X, (HEIGHT - 16) / 2);
        graphics.drawString(font, ScannerText.STUDY.get(), TEXT_X, (HEIGHT - font.lineHeight) / 2 + 1, TEXT_COLOR,
                false);
        return timeSinceLastVisible - shownSince < DISPLAY_MILLIS * toasts.getNotificationDisplayTimeMultiplier() ?
                Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public int width() {
        return Math.max(MIN_WIDTH, TEXT_X + Minecraft.getInstance().font.width(ScannerText.STUDY.get()) + PADDING);
    }

    @Override
    public int height() {
        return HEIGHT;
    }
}
