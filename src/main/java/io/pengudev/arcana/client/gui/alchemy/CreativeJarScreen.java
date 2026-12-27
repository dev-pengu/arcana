package io.pengudev.arcana.client.gui.alchemy;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.menu.CreativeJarMenu;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CreativeJarScreen extends AbstractContainerScreen<CreativeJarMenu> {

    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int HOVER = 0x80FFFFFF;
    private static final int CHOSEN = 0xFFFFD84A;
    private static final int LABEL = 0x404040;

    private static final int COLUMNS = 9;
    private static final int CELL = 18;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 18;

    private final List<Aspect> choices = CreativeJarMenu.choices();

    public CreativeJarScreen(CreativeJarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        int rows = (choices.size() + 1 + COLUMNS - 1) / COLUMNS;
        imageWidth = 176;
        imageHeight = GRID_Y + rows * CELL + 8;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int hovered = buttonAt(mouseX, mouseY);
        if (hovered >= 0) {
            graphics.renderTooltip(font, hovered == CreativeJarMenu.EMPTY_BUTTON ?
                    AlchemyText.CREATIVE_JAR_EMPTY.text() : choices.get(hovered - 1).getDescription(), mouseX, mouseY);
        }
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
        int chosen = chosenButton();
        int hovered = buttonAt(mouseX, mouseY);
        for (int button = 0; button <= choices.size(); button++) {
            int cellX = x + GRID_X + button % COLUMNS * CELL;
            int cellY = y + GRID_Y + button / COLUMNS * CELL;
            graphics.fill(cellX, cellY, cellX + CELL, cellY + CELL, SLOT);
            graphics.fill(cellX, cellY, cellX + CELL - 1, cellY + 1, SLOT_SHADOW);
            graphics.fill(cellX, cellY, cellX + 1, cellY + CELL - 1, SLOT_SHADOW);
            graphics.fill(cellX + 1, cellY + CELL - 1, cellX + CELL, cellY + CELL, SLOT_LIGHT);
            graphics.fill(cellX + CELL - 1, cellY + 1, cellX + CELL, cellY + CELL, SLOT_LIGHT);
            if (button == chosen) {
                graphics.renderOutline(cellX, cellY, CELL, CELL, CHOSEN);
            }
            if (button != CreativeJarMenu.EMPTY_BUTTON) {
                graphics.blit(AspectDisplay.texture(choices.get(button - 1)), cellX + 1, cellY + 1, 0, 0, 16, 16,
                        16, 16);
            }
            if (button == hovered) {
                graphics.fill(cellX + 1, cellY + 1, cellX + CELL - 1, cellY + CELL - 1, HOVER);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, LABEL, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        int button = buttonAt(mouseX, mouseY);
        if (button >= 0 && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private int buttonAt(double mouseX, double mouseY) {
        int column = (int) Math.floor((mouseX - leftPos - GRID_X) / CELL);
        int row = (int) Math.floor((mouseY - topPos - GRID_Y) / CELL);
        if (column < 0 || column >= COLUMNS || row < 0) {
            return -1;
        }
        int button = row * COLUMNS + column;
        return button <= choices.size() ? button : -1;
    }

    private int chosenButton() {
        if (minecraft == null || minecraft.level == null ||
                !(minecraft.level.getBlockEntity(menu.getPos()) instanceof JarBlockEntity jar) || jar.isEmpty()) {
            return CreativeJarMenu.EMPTY_BUTTON;
        }
        int index = choices.indexOf(jar.getAspect());
        return index < 0 ? CreativeJarMenu.EMPTY_BUTTON : index + 1;
    }
}
