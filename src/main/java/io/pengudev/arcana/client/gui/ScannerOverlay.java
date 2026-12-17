package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.ClientScans;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.item.ScannerItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * While the player looks through the scanner at something they have already scanned, shows its name
 * and aspects under the crosshair: each aspect's icon with its count in the corner, as items show
 * theirs.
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

    /** Draws the overlay; registered above the crosshair. */
    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui ||
                !ScannerItem.isScanning(player.getUseItem(), player)) {
            return;
        }
        ScanTargeting.Looked looked = ScanTargeting.lookedAt(player);
        if (looked == null || !ClientScans.scans().contains(looked.target())) {
            return;
        }
        Font font = minecraft.font;
        int centreX = width / 2;
        int centreY = height / 2;
        graphics.drawCenteredString(font, looked.name(), centreX, centreY + NAME_Y, NAME_COLOR);

        AspectList aspects = ArcanaAPI.get().scanning().getPoints(looked.target());
        int x = centreX - (aspects.size() * ICON_STEP - (ICON_STEP - ICON_SIZE)) / 2;
        int y = centreY + ICONS_Y;
        for (AspectStack stack : aspects) {
            graphics.blit(icon(stack.getAspect()), x, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
            String count = String.valueOf((int) stack.getAmount());
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.drawString(font, count, x + ICON_SIZE + 1 - font.width(count), y + ICON_SIZE - 7, COUNT_COLOR,
                    true);
            graphics.pose().popPose();
            x += ICON_STEP;
        }
    }

    private static ResourceLocation icon(Aspect aspect) {
        ResourceLocation id = aspect.id();
    return Constants.resource(
        id == null ? "arcana" : id.getNamespace(),
        "textures/aspect/" + (id == null ? "empty" : id.getPath()) + ".png");
    }
}
