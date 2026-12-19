package io.pengudev.arcana.client.toast;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.item.ScannerText;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Tells the player they discovered new aspects: their icons, with the name if there is just one.
 * Discoveries while it shows are added to it and it starts its time again.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class AspectDiscoveredToast implements Toast {

    private static final long DISPLAY_MILLIS = 5000;
    private static final int HEIGHT = 32;
    private static final int PADDING = 8;
    private static final int TITLE_Y = 6;
    private static final int ICON_Y = 16;
    private static final int ICON_SIZE = 12;
    private static final int GAP = 4;
    private static final int MIN_WIDTH = 160;
    private static final int TITLE_COLOR = 0xFFD8B6FF;
    private static final int NAME_COLOR = 0xFFFFFFFF;

    private final List<Aspect> aspects = new ArrayList<>();
    private long shownSince;
    private boolean changed = true;

    private AspectDiscoveredToast(List<Aspect> aspects) {
        this.aspects.addAll(aspects);
    }

    public static void show(Collection<ResourceLocation> ids) {
        List<Aspect> found = new ArrayList<>();
        for (ResourceLocation id : ids) {
            Aspect aspect = ArcanaAPI.get().aspect().get(id);
            if (aspect != null) {
                found.add(aspect);
            }
        }
        if (found.isEmpty()) {
            return;
        }
        ToastComponent toasts = Minecraft.getInstance().getToasts();
        AspectDiscoveredToast showing = toasts.getToast(AspectDiscoveredToast.class, NO_TOKEN);
        if (showing != null) {
            found.stream().filter(aspect -> !showing.aspects.contains(aspect)).forEach(showing.aspects::add);
            showing.changed = true;
        } else {
            toasts.addToast(new AspectDiscoveredToast(found));
        }
    }

    private Component title() {
        return (aspects.size() == 1 ? ScannerText.ASPECT_DISCOVERED : ScannerText.ASPECTS_DISCOVERED).get();
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long timeSinceLastVisible) {
        if (changed) {
            shownSince = timeSinceLastVisible;
            changed = false;
        }
        Font font = toasts.getMinecraft().font;
        ToastBackground.draw(graphics, width(), height());
        graphics.drawString(font, title(), PADDING, TITLE_Y, TITLE_COLOR, false);
        int x = PADDING;
        for (Aspect aspect : aspects) {
            graphics.blit(AspectDisplay.texture(aspect), x, ICON_Y, ICON_SIZE, ICON_SIZE, 0, 0, 16, 16, 16, 16);
            x += ICON_SIZE + GAP;
        }
        if (aspects.size() == 1) {
            graphics.drawString(font, aspects.get(0).getDescription(), x, ICON_Y + 2, NAME_COLOR, true);
        }
        return timeSinceLastVisible - shownSince < DISPLAY_MILLIS * toasts.getNotificationDisplayTimeMultiplier() ?
                Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public int width() {
        Font font = Minecraft.getInstance().font;
        int icons = PADDING * 2 + aspects.size() * (ICON_SIZE + GAP) +
                (aspects.size() == 1 ? font.width(aspects.get(0).getDescription()) : -GAP);
        return Math.max(MIN_WIDTH, Math.max(icons, PADDING * 2 + font.width(title())));
    }

    @Override
    public int height() {
        return HEIGHT;
    }
}
