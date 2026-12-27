package io.pengudev.arcana.client.gui.alchemy;

import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.menu.EssentiaPumpMenu;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPumpScreen extends AbstractContainerScreen<EssentiaPumpMenu> {

    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int LABEL = 0x404040;

    public EssentiaPumpScreen(EssentiaPumpMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, PANEL);
        graphics.fill(x, y, x + imageWidth - 1, y + 1, LIGHT);
        graphics.fill(x, y, x + 1, y + imageHeight - 1, LIGHT);
        graphics.fill(x + 1, y + imageHeight - 1, x + imageWidth, y + imageHeight, SHADOW);
        graphics.fill(x + imageWidth - 1, y + 1, x + imageWidth, y + imageHeight, SHADOW);
        for (Slot slot : menu.slots) {
            int slotX = x + slot.x - 1;
            int slotY = y + slot.y - 1;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, SLOT);
            graphics.fill(slotX, slotY, slotX + 17, slotY + 1, SLOT_SHADOW);
            graphics.fill(slotX, slotY, slotX + 1, slotY + 17, SLOT_SHADOW);
            graphics.fill(slotX + 1, slotY + 17, slotX + 18, slotY + 18, SLOT_LIGHT);
            graphics.fill(slotX + 17, slotY + 1, slotX + 18, slotY + 18, SLOT_LIGHT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component filter = AlchemyText.PUMP_FILTER.text();
        Component upgrades = AlchemyText.PUMP_UPGRADES.text();
        graphics.drawString(font, filter, EssentiaPumpMenu.FILTER_X + 8 - font.width(filter) / 2,
                EssentiaPumpMenu.SLOT_Y - 11, LABEL, false);
        graphics.drawString(font, upgrades, EssentiaPumpMenu.UPGRADE_X + 17 - font.width(upgrades) / 2,
                EssentiaPumpMenu.SLOT_Y - 11, LABEL, false);
    }
}
