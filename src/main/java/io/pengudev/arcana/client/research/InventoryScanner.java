package io.pengudev.arcana.client.research;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.client.gui.AspectListTooltip;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.ScanItemPacket;
import io.pengudev.arcana.common.research.ScanTargets;
import io.pengudev.arcana.research.ScanTarget;
import io.pengudev.arcana.server.research.ScannerTracker;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Scanning items in an open inventory: holding the scanner on the cursor over an item the player
 * hasn't fully scanned, its item and all its parts, scans it after {@link ScannerTracker#SCAN_TICKS} ticks, with
 * animated dots by the
 * cursor meanwhile. The server checks and makes the scan, and what was learned is shown in toasts.
 * Hovering an item already scanned with the scanner on the cursor shows its aspects in a tooltip,
 * since items show no tooltip of their own while something is on the cursor. Without the scanner,
 * {@link io.pengudev.arcana.client.ForgeClientEventListener} adds them to the item's own tooltip,
 * unless that is turned off in the client config.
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
    private static @Nullable List<ScanTarget> targets;
    private static int ticks;
    private static @Nullable List<ScanTarget> pending;
    private static int pendingTicks;

    public static void tick(Minecraft minecraft) {
        if (pending != null && (ClientScans.scannedAll(pending) || pending.equals(ClientScans.lacking()) ||
                ++pendingTicks > PENDING_TICKS)) {
            pending = null;
        }
        Slot hovered = hoveredScannableSlot(minecraft);
        if (hovered == null) {
            reset();
            return;
        }
        List<ScanTarget> hoveredTargets = ScanTargets.of(hovered.getItem());
        if (ClientScans.scannedAll(hoveredTargets) || hoveredTargets.equals(pending) ||
                hoveredTargets.equals(ClientScans.lacking())) {
            reset();
            return;
        }
        if (hovered != slot || !hoveredTargets.equals(targets)) {
            slot = hovered;
            targets = hoveredTargets;
            ticks = 0;
        }
        if (++ticks >= ScannerTracker.SCAN_TICKS && minecraft.screen instanceof AbstractContainerScreen<?> screen) {
            NetworkService.sendToServer(new ScanItemPacket(screen.getMenu().containerId, hovered.index,
                    hovered.getItem().copy()));
            pending = hoveredTargets;
            pendingTicks = 0;
            reset();
        }
    }

    public static void render(AbstractContainerScreen<?> screen, GuiGraphics graphics, int mouseX, int mouseY) {
        if (targets == null) {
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
        List<ScanTarget> hoveredTargets = ScanTargets.of(hovered.getItem());
        if (hoveredTargets.equals(ClientScans.lacking()) && !ClientScans.scannedAll(hoveredTargets)) {
            graphics.renderComponentTooltip(minecraft.font, List.of(hovered.getItem().getHoverName(),
                    ScannerText.LACKING_KNOWLEDGE.get().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            return;
        }
        AspectList aspects = scannedAspects(hovered.getItem());
        if (aspects == null) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(hovered.getItem().getHoverName());
        if (aspects.isEmpty()) {
            lines.add(ScannerText.NO_ASPECTS.get().withStyle(ChatFormatting.GRAY));
        }
        graphics.renderTooltip(minecraft.font, lines,
                aspects.isEmpty() ? Optional.empty() : Optional.of(new AspectListTooltip(aspects)), mouseX, mouseY);
    }

    /** The points the stack's targets give, once the player has scanned them all; {@code null} until then. */
    public static @Nullable AspectList scannedAspects(ItemStack stack) {
        List<ScanTarget> targets = ScanTargets.of(stack);
        if (targets.isEmpty() || !ClientScans.scannedAll(targets)) {
            return null;
        }
        Map<ScanTarget, AspectList> known = ScanTargets.knownPoints(stack);
        AspectList aspects = AspectList.EMPTY;
        for (ScanTarget target : targets) {
            aspects = aspects.add(ScanTargets.points(target, known));
        }
        return aspects;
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
        targets = null;
        ticks = 0;
    }
}
