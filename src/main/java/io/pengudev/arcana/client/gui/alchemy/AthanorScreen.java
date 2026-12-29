package io.pengudev.arcana.client.gui.alchemy;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.client.gui.ContainerWidgets;
import io.pengudev.arcana.client.gui.GhostItemRenderer;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.blockentity.AthanorBlockEntity;
import io.pengudev.arcana.common.menu.AthanorMenu;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AthanorScreen extends AbstractContainerScreen<AthanorMenu> {

    private static final float GHOST_ALPHA = 0.35F;
    private static final int LABEL = 0xE0C8B0;
    private static final int WATER = 0x3F76E4;
    private final ItemStack ghostFuel = new ItemStack(Items.COAL);
    private final ItemStack ghostFilter = new ItemStack(ArcanaItems.ARCANIUM_FILTER.get());
    private final ItemStack waterIcon = new ItemStack(Items.WATER_BUCKET);
    private final ItemStack ghostJar = new ItemStack(ArcanaBlocks.JAR.get());

    private @Nullable Button ventButton;

    public AthanorScreen(AthanorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = AthanorMenu.FRAME_WIDTH;
        imageHeight = AthanorMenu.FRAME_HEIGHT + ContainerWidgets.INVENTORY_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        ventButton = addRenderableWidget(Button.builder(ventLabel(), button -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AthanorMenu.TOGGLE_VENTING_BUTTON);
            }
        })
                .bounds(leftPos + AthanorMenu.VENT_X, topPos + AthanorMenu.VENT_Y, AthanorMenu.VENT_WIDTH,
                        AthanorMenu.VENT_HEIGHT)
                .tooltip(Tooltip.create(AlchemyText.ATHANOR_VENTING_TOOLTIP.text()))
                .build());
    }

    private Component ventLabel() {
        return (menu.venting() ? AlchemyText.ATHANOR_VENTING_ON : AlchemyText.ATHANOR_VENTING_OFF).text();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (ventButton != null) {
            ventButton.setMessage(ventLabel());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderTankTooltips(graphics, mouseX, mouseY);
    }

    private void renderTankTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        int tankY = topPos + AthanorMenu.TOP_Y;
        if (ContainerWidgets.overTank(leftPos + AthanorMenu.WATER_X, tankY, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(AlchemyText.ATHANOR_WATER.text(),
                    AlchemyText.ATHANOR_WATER_AMOUNT.text(menu.water(), AthanorBlockEntity.WATER_CAPACITY)),
                    mouseX, mouseY);
            return;
        }
        if (ContainerWidgets.overTank(leftPos + AthanorMenu.ESSENTIA_POOL_X, tankY, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, poolTooltip(), mouseX, mouseY);
            return;
        }
        Slot jar = menu.slots.get(3);
        if (!jar.hasItem() && isHovering(jar.x, jar.y, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(AlchemyText.ATHANOR_JAR_TOOLTIP.text(
                    ConfigModules.get(AlchemyConfig.class).athanorJarCapacity), TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    private static final int TOOLTIP_WIDTH = 180;

    private List<Component> poolTooltip() {
        Map<Aspect, Integer> pool = menu.pool();
        List<Component> lines = new ArrayList<>();
        lines.add(AlchemyText.ATHANOR_ESSENTIA.text());
        int total = 0;
        for (Map.Entry<Aspect, Integer> entry : pool.entrySet()) {
            total += entry.getValue();
            MutableComponent line = AlchemyText.ATHANOR_POOL_ASPECT.text(AspectDisplay.name(entry.getKey()),
                    entry.getValue());
            lines.add(entry.getKey() == menu.pushing() ? line.withStyle(ChatFormatting.GOLD) :
                    line.withStyle(ChatFormatting.GRAY));
        }
        lines.add(pool.isEmpty() ? AlchemyText.TANK_EMPTY.text().withStyle(ChatFormatting.DARK_GRAY) :
                AlchemyText.TANK_AMOUNT.text(total, menu.capacity()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        ContainerWidgets.frame(graphics, leftPos, topPos, imageWidth, AthanorMenu.FRAME_HEIGHT);
        ContainerWidgets.inventory(graphics, leftPos + AthanorMenu.INVENTORY_LEFT, topPos + AthanorMenu.FRAME_HEIGHT);
        int tankY = topPos + AthanorMenu.TOP_Y;

        int waterX = leftPos + AthanorMenu.WATER_X;
        ContainerWidgets.tank(graphics, waterX, tankY, 0, menu.water() / (float) AthanorBlockEntity.WATER_CAPACITY,
                WATER);
        graphics.renderItem(waterIcon, waterX + ContainerWidgets.TANK_ICON, tankY + ContainerWidgets.TANK_ICON);

        ContainerWidgets.fuelGauge(graphics, leftPos + AthanorMenu.GAUGE_X, tankY, menu.burnLeft());
        ContainerWidgets.itemSlot(graphics, leftPos + AthanorMenu.WIDGET_X, topPos + AthanorMenu.INPUT_WIDGET_Y);
        ContainerWidgets.itemSlot(graphics, leftPos + AthanorMenu.WIDGET_X, topPos + AthanorMenu.FILTER_WIDGET_Y);

        ContainerWidgets.progress(graphics, leftPos + AthanorMenu.PROGRESS_ARROW_X,
                topPos + AthanorMenu.PROGRESS_ARROW_Y,
                menu.progress());

        Map<Aspect, Integer> pool = menu.pool();
        int total = 0;
        for (int amount : pool.values()) {
            total += amount;
        }
        int poolX = leftPos + AthanorMenu.ESSENTIA_POOL_X;
        ContainerWidgets.tank(graphics, poolX, tankY, 1, menu.capacity() <= 0 ? 0 : total / (float) menu.capacity(),
                mixedColour(pool));
        Aspect pushing = menu.pushing();
        if (pushing != Aspect.EMPTY && pool.containsKey(pushing)) {
            ContainerWidgets.tankIcon(graphics, poolX, tankY, AspectDisplay.icon(pushing), 1);
        }
        ContainerWidgets.itemSlot(graphics, leftPos + AthanorMenu.JAR_WIDGET_X, topPos + AthanorMenu.JAR_WIDGET_Y);

        Slot fuel = menu.slots.get(0);
        if (!fuel.hasItem()) {
            GhostItemRenderer.render(graphics, ghostFuel, leftPos + fuel.x, topPos + fuel.y, GHOST_ALPHA);
        }
        Slot filter = menu.slots.get(2);
        if (!filter.hasItem()) {
            GhostItemRenderer.render(graphics, ghostFilter, leftPos + filter.x, topPos + filter.y, GHOST_ALPHA);
        }
        Slot jar = menu.slots.get(3);
        if (!jar.hasItem()) {
            GhostItemRenderer.render(graphics, ghostJar, leftPos + jar.x, topPos + jar.y, GHOST_ALPHA);
        }
    }

    static int mixedColour(Map<Aspect, Integer> pool) {
        long red = 0;
        long green = 0;
        long blue = 0;
        long total = 0;
        for (Map.Entry<Aspect, Integer> entry : pool.entrySet()) {
            int rgb = colour(entry.getKey());
            int amount = entry.getValue();
            red += (long) (rgb >> 16 & 0xFF) * amount;
            green += (long) (rgb >> 8 & 0xFF) * amount;
            blue += (long) (rgb & 0xFF) * amount;
            total += amount;
        }
        if (total <= 0) {
            return 0xFFFFFF;
        }
        return (int) (red / total) << 16 | (int) (green / total) << 8 | (int) (blue / total);
    }

    static int colour(Aspect aspect) {
        ColorRange colors = aspect == Aspect.EMPTY ? null : aspect.colors();
        return colors == null ? 0xFFFFFF : colors.get(2);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int tankCentre = ContainerWidgets.TANK_WIDTH / 2;
        int widgetCentre = ContainerWidgets.ITEM_SLOT_WIDTH / 2;
        centred(graphics, AlchemyText.ATHANOR_WATER.text(), AthanorMenu.WATER_X + tankCentre, AthanorMenu.LABEL_Y);
        centred(graphics, AlchemyText.ATHANOR_FUEL.text(), AthanorMenu.GAUGE_X + widgetCentre, AthanorMenu.LABEL_Y);
        centred(graphics, AlchemyText.ATHANOR_INPUT.text(), AthanorMenu.WIDGET_X + widgetCentre, AthanorMenu.LABEL_Y);
        centred(graphics, AlchemyText.ATHANOR_FILTER.text(), AthanorMenu.WIDGET_X + widgetCentre,
                AthanorMenu.FILTER_LABEL_Y);
        centred(graphics, AlchemyText.ATHANOR_ESSENTIA.text(), AthanorMenu.ESSENTIA_POOL_X + tankCentre,
                AthanorMenu.LABEL_Y);
        centred(graphics, AlchemyText.ATHANOR_JAR.text(), AthanorMenu.JAR_WIDGET_X + widgetCentre, AthanorMenu.LABEL_Y);
    }

    private void centred(GuiGraphics graphics, Component text, int centreX, int y) {
        graphics.drawString(font, text, centreX - font.width(text) / 2, y, LABEL, false);
    }
}
