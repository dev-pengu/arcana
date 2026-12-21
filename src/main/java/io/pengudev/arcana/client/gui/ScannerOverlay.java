package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.research.ClientScans;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * While the player looks through the scanner at something they have already scanned, shows its name
 * and aspects under the crosshair: each aspect's icon with its count in the corner, as items show
 * theirs. If a scan of it failed because the player lacks the aspects to make sense of it, says so
 * instead.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScannerOverlay {

    public static final String ID = "scanner_aspects";

    private static final int NAME_Y = 14;
    private static final int ICONS_Y = 26;
    private static final int ICON_SIZE = 16;
    private static final int ICON_STEP = 20;
    private static final int NAME_COLOR = 0xFFE0C0FF;
    private static final int COUNT_COLOR = 0xFFFFFFFF;
    private static final int LACKING_COLOR = 0xFFB0A0C0;

    /** Draws the overlay; registered above the crosshair. */
    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui ||
                !ScannerItem.isScanning(player.getUseItem(), player)) {
            return;
        }
        ScanTargeting.Looked looked = ScanTargeting.lookedAt(player);
        if (looked == null) {
            return;
        }
        Font font = minecraft.font;
        int centreX = width / 2;
        int centreY = height / 2;
        if (!ClientScans.scannedAll(looked.targets())) {
            if (looked.targets().equals(ClientScans.lacking())) {
                graphics.drawCenteredString(font, looked.name(), centreX, centreY + NAME_Y, NAME_COLOR);
                graphics.drawCenteredString(font, ScannerText.LACKING_KNOWLEDGE.get(), centreX, centreY + ICONS_Y,
                        LACKING_COLOR);
            }
            return;
        }
        graphics.drawCenteredString(font, looked.name(), centreX, centreY + NAME_Y, NAME_COLOR);

        AspectList aspects = AspectList.EMPTY;
        for (ScanTarget target : looked.targets()) {
            aspects = aspects.add(ArcanaAPI.get().scanning().getPoints(target));
        }
        int x = centreX - (aspects.size() * ICON_STEP - (ICON_STEP - ICON_SIZE)) / 2;
        int y = centreY + ICONS_Y;
        for (AspectStack stack : aspects) {
            graphics.blit(AspectDisplay.icon(stack.getAspect()), x, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE,
                    ICON_SIZE);
            String count = String.valueOf((int) stack.getAmount());
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.drawString(font, count, x + ICON_SIZE + 1 - font.width(count), y + ICON_SIZE - 7, COUNT_COLOR,
                    true);
            graphics.pose().popPose();
            x += ICON_STEP;
        }
    }
}
