package io.pengudev.arcana.client.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.client.gui.AspectListTooltip;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.ScanItemPacket;
import io.pengudev.arcana.research.ScanTarget;
import io.pengudev.arcana.server.research.ScannerTracker;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Scanning items in an open inventory: holding the scanner on the cursor over an item the player
 * hasn't scanned scans it after {@link ScannerTracker#SCAN_TICKS} ticks, with animated dots by the
 * cursor meanwhile. The server checks and makes the scan, and what was learned is shown in toasts.
 * Hovering an item already scanned shows its aspects in a tooltip.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class InventoryScanner {

    private static final int DOT_TICKS = 5;
    private static final int PENDING_TICKS = 40;
    private static final int CURSOR_OFFSET_X = 12;
    private static final int CURSOR_OFFSET_Y = -12;
    private static final int DOTS_COLOR = 0xFFE0C0FF;
    private static final float Z = 400;

    private static @Nullable Slot slot;
    private static @Nullable ScanTarget target;
    private static int ticks;
    private static @Nullable ScanTarget pending;
    private static int pendingTicks;

    public static void tick(Minecraft minecraft) {
        if (pending != null && (ClientScans.scans().contains(pending) || pending.equals(ClientScans.lacking()) ||
                ++pendingTicks > PENDING_TICKS)) {
            pending = null;
        }
        Slot hovered = hoveredScannableSlot(minecraft);
        if (hovered == null) {
            reset();
            return;
        }
        ScanTarget hoveredTarget = ScanTarget.of(hovered.getItem());
        if (ClientScans.scans().contains(hoveredTarget) || hoveredTarget.equals(pending) ||
                hoveredTarget.equals(ClientScans.lacking())) {
            reset();
            return;
        }
        if (hovered != slot || !hoveredTarget.equals(target)) {
            slot = hovered;
            target = hoveredTarget;
            ticks = 0;
        }
        if (++ticks >= ScannerTracker.SCAN_TICKS && minecraft.screen instanceof AbstractContainerScreen<?> screen) {
            NetworkService.sendToServer(new ScanItemPacket(screen.getMenu().containerId, hovered.index,
                    BuiltInRegistries.ITEM.getKey(hovered.getItem().getItem())));
            pending = hoveredTarget;
            pendingTicks = 0;
            reset();
        }
    }

    public static void render(AbstractContainerScreen<?> screen, GuiGraphics graphics, int mouseX, int mouseY) {
        if (target == null) {
            renderScannedTooltip(graphics, mouseX, mouseY);
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, Z);
        String dots = ".".repeat(1 + ticks / DOT_TICKS % 3);
        graphics.drawString(Minecraft.getInstance().font, dots, mouseX + CURSOR_OFFSET_X, mouseY + CURSOR_OFFSET_Y,
                DOTS_COLOR, true);
        graphics.pose().popPose();
    }

    private static void renderScannedTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        Slot hovered = hoveredScannableSlot(minecraft);
        if (hovered == null) {
            return;
        }
        ScanTarget hoveredTarget = ScanTarget.of(hovered.getItem());
        if (hoveredTarget.equals(ClientScans.lacking()) && !ClientScans.scans().contains(hoveredTarget)) {
            graphics.renderComponentTooltip(minecraft.font, List.of(hovered.getItem().getHoverName(),
                    ScannerText.LACKING_KNOWLEDGE.get().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            return;
        }
        if (!ClientScans.scans().contains(hoveredTarget)) {
            return;
        }
        AspectList aspects = ArcanaAPI.get().scanning().getPoints(hoveredTarget);
        List<Component> lines = new ArrayList<>();
        lines.add(hovered.getItem().getHoverName());
        if (aspects.isEmpty()) {
            lines.add(ScannerText.NO_ASPECTS.get().withStyle(ChatFormatting.GRAY));
        }
        graphics.renderTooltip(minecraft.font, lines,
                aspects.isEmpty() ? Optional.empty() : Optional.of(new AspectListTooltip(aspects)), mouseX, mouseY);
    }

    private static @Nullable Slot hoveredScannableSlot(Minecraft minecraft) {
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> screen) ||
                !(screen.getMenu().getCarried().getItem() instanceof ScannerItem)) {
            return null;
        }
        Slot hovered = screen.getSlotUnderMouse();
        return hovered != null && hovered.hasItem() ? hovered : null;
    }

    private static void reset() {
        slot = null;
        target = null;
        ticks = 0;
    }
}
