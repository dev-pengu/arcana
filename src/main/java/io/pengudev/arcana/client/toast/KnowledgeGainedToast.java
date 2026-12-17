package io.pengudev.arcana.client.toast;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.item.ScannerText;

import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class KnowledgeGainedToast implements Toast {

    private static final long DISPLAY_MILLIS = 5000;
    private static final int HEIGHT = 32;
    private static final int PADDING = 8;
    private static final int TITLE_Y = 6;
    private static final int ICON_Y = 17;
    private static final int ICON_SIZE = 12;
    private static final int COUNT_GAP = 2;
    private static final int ENTRY_GAP = 6;
    private static final int MIN_WIDTH = 160;
    private static final int TITLE_COLOR = 0xFFD8B6FF;
    private static final int COUNT_COLOR = 0xFFFFFFFF;

    private final Map<Aspect, Integer> points = new LinkedHashMap<>();
    private long shownSince;
    private boolean changed = true;

    private KnowledgeGainedToast(Map<Aspect, Integer> points) {
        this.points.putAll(points);
    }

    public static void show(Map<ResourceLocation, Integer> gained) {
        Map<Aspect, Integer> byAspect = new LinkedHashMap<>();
        gained.forEach((id, amount) -> {
            Aspect aspect = ArcanaAPI.get().aspect().get(id);
            if (aspect != null && amount > 0) {
                byAspect.merge(aspect, amount, Integer::sum);
            }
        });
        if (byAspect.isEmpty()) {
            return;
        }
        ToastComponent toasts = Minecraft.getInstance().getToasts();
        KnowledgeGainedToast showing = toasts.getToast(KnowledgeGainedToast.class, NO_TOKEN);
        if (showing != null) {
            byAspect.forEach((aspect, amount) -> showing.points.merge(aspect, amount, Integer::sum));
            showing.changed = true;
        } else {
            toasts.addToast(new KnowledgeGainedToast(byAspect));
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
        graphics.drawString(font, ScannerText.KNOWLEDGE_GAINED.get(), PADDING, TITLE_Y, TITLE_COLOR, false);
        int x = PADDING;
        for (Map.Entry<Aspect, Integer> entry : points.entrySet()) {
            graphics.blit(icon(entry.getKey()), x, ICON_Y, ICON_SIZE, ICON_SIZE, 0, 0, 16, 16, 16, 16);
            x += ICON_SIZE + COUNT_GAP;
            String count = String.valueOf(entry.getValue());
            graphics.drawString(font, count, x, ICON_Y + 2, COUNT_COLOR, true);
            x += font.width(count) + ENTRY_GAP;
        }
        return timeSinceLastVisible - shownSince < DISPLAY_MILLIS * toasts.getNotificationDisplayTimeMultiplier() ?
                Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public int width() {
        Font font = Minecraft.getInstance().font;
        int entries = PADDING * 2 - ENTRY_GAP;
        for (int count : points.values()) {
            entries += ICON_SIZE + COUNT_GAP + font.width(String.valueOf(count)) + ENTRY_GAP;
        }
        int title = PADDING * 2 + font.width(ScannerText.KNOWLEDGE_GAINED.get());
        return Math.max(MIN_WIDTH, Math.max(entries, title));
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    private static ResourceLocation icon(Aspect aspect) {
        ResourceLocation id = aspect.id();
    return Constants.resource(
        id == null ? "arcana" : id.getNamespace(),
        "textures/aspect/" + (id == null ? "empty" : id.getPath()) + ".png");
    }
}
