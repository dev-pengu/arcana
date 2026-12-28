package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.research.ClientScans;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.node.AuraNode;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * While the player looks through the scanner at something they have already scanned, shows its name
 * and aspects under the crosshair: each aspect's icon with its count in the corner, as items show
 * theirs. If a scan of it failed because the player lacks the aspects to make sense of it, says so
 * instead.
 *
 * <p>
 * For an aura node, shows its type and modifier and the vis it holds of each aspect over its maximum, whether
 * or not it has been scanned; scanning it gives a few research points of each aspect, not its vis.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScannerOverlay {

    public static final String ID = "scanner_aspects";

    private static final int NAME_Y = 14;
    private static final int ICONS_Y = 26;
    private static final int ICON_SIZE = 16;
    private static final int ICON_STEP = 20;
    private static final int NODE_ICON_STEP = 36;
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
        Font font = minecraft.font;
        int centreX = width / 2;
        int centreY = height / 2;
        ScanTargeting.Looked looked = ScanTargeting.lookedAt(player);
        if (looked == null) {
            return;
        }
        if (looked.node() != null) {
            int bottom = renderNode(graphics, font, looked.node(), looked.name(), centreX, centreY);
            if (looked.targets().equals(ClientScans.lacking())) {
                graphics.drawCenteredString(font, ScannerText.LACKING_KNOWLEDGE.get(), centreX, bottom + 4,
                        LACKING_COLOR);
            }
            return;
        }
        if (!ClientScans.scannedAll(looked.targets())) {
            if (looked.targets().equals(ClientScans.lacking())) {
                graphics.drawCenteredString(font, looked.name(), centreX, centreY + NAME_Y, NAME_COLOR);
                graphics.drawCenteredString(font, ScannerText.LACKING_KNOWLEDGE.get(), centreX, centreY + ICONS_Y,
                        LACKING_COLOR);
            }
            return;
        }
        renderAspects(graphics, font, looked.name(), looked.points(), centreX, centreY);
    }

    public static int renderAspects(GuiGraphics graphics, Font font, Component name, AspectList aspects,
                                    int centreX, int centreY) {
        graphics.drawCenteredString(font, name, centreX, centreY + NAME_Y, NAME_COLOR);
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
        return aspects.isEmpty() ? y : y + ICON_SIZE;
    }

    public static void renderLineUnder(GuiGraphics graphics, Font font, Component line, int centreX, int y) {
        graphics.drawCenteredString(font, line, centreX, y + 2, LACKING_COLOR);
    }

    public static int renderNode(GuiGraphics graphics, Font font, AuraNode node, Component name, int centreX,
                                 int centreY) {
        graphics.drawCenteredString(font, name, centreX, centreY + NAME_Y, NAME_COLOR);
        List<Aspect> aspects = node.getAspects();
        if (aspects.isEmpty()) {
            graphics.drawCenteredString(font, ScannerText.NODE_EMPTY.get(), centreX, centreY + ICONS_Y, LACKING_COLOR);
            return centreY + ICONS_Y + font.lineHeight;
        }
        int x = centreX - (aspects.size() * NODE_ICON_STEP - (NODE_ICON_STEP - ICON_SIZE)) / 2;
        int y = centreY + ICONS_Y;
        for (Aspect aspect : aspects) {
            graphics.blit(AspectDisplay.icon(aspect), x, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
            Component vis = ScannerText.NODE_VIS.get((int) node.getVis(aspect), node.getMaxVis(aspect));
            graphics.drawCenteredString(font, vis, x + ICON_SIZE / 2, y + ICON_SIZE + 2, COUNT_COLOR);
            x += NODE_ICON_STEP;
        }
        return y + ICON_SIZE + 2 + font.lineHeight;
    }
}
