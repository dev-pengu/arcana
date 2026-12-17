package io.pengudev.arcana.client.toast;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ToastBackground {

    private static final int FRAME_WIDTH = 160;
    private static final int CAP = 10;
    private static final int MIDDLE = FRAME_WIDTH - CAP * 2;
    private static final int V = 0;

    static void draw(GuiGraphics graphics, int width, int height) {
        graphics.blit(Toast.TEXTURE, 0, 0, 0, V, CAP, height);
        for (int x = CAP; x < width - CAP; x += MIDDLE) {
            graphics.blit(Toast.TEXTURE, x, 0, CAP, V, Math.min(MIDDLE, width - CAP - x), height);
        }
        graphics.blit(Toast.TEXTURE, width - CAP, 0, FRAME_WIDTH - CAP, V, CAP, height);
    }
}
