package io.pengudev.arcana.client.gui.alchemy;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.client.gui.ContainerWidgets;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.menu.AlembicMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AlembicScreen extends AbstractContainerScreen<AlembicMenu> {

    private static final float GHOST_ALPHA = 0.35F;
    private static final int FRAME_PADDING = 9;
    private static final int FRAME_BOTTOM_PADDING = ContainerWidgets.FRAME_BORDER;
    private static final int LOCKED_EDGE = 0xFFE8C060;

    private static final int FRAME_WIDTH = ContainerWidgets.TANK_WIDTH + 2 * FRAME_PADDING;
    private static final int FRAME_HEIGHT = ContainerWidgets.TANK_HEIGHT + FRAME_PADDING + FRAME_BOTTOM_PADDING;

    public AlembicScreen(AlembicMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = ContainerWidgets.INVENTORY_WIDTH;
        imageHeight = FRAME_HEIGHT + ContainerWidgets.INVENTORY_HEIGHT;
    }

    private int tankX() {
        return leftPos + (imageWidth - FRAME_WIDTH) / 2 + FRAME_PADDING;
    }

    private int tankY() {
        return topPos + FRAME_PADDING;
    }

    public @Nullable Rect2i aspectDropArea() {
        return menu.takesFilter() ?
                new Rect2i(tankX(), tankY(), ContainerWidgets.TANK_BOX_SIZE, ContainerWidgets.TANK_BOX_SIZE) : null;
    }

    public void dropAspect(Aspect aspect) {
        int button = AlembicMenu.filterButton(aspect);
        if (menu.takesFilter() && button >= 0) {
            click(button);
        }
    }

    private void click(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && ContainerWidgets.overTankBox(tankX(), tankY(), mouseX, mouseY) &&
                (menu.isLocked() || menu.amount() > 0)) {
            click(AlembicMenu.TOGGLE_LOCK_BUTTON);
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (ContainerWidgets.overTank(tankX(), tankY(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, tankTooltip(), mouseX, mouseY);
        }
    }

    private List<Component> tankTooltip() {
        List<Component> lines = new ArrayList<>();
        Aspect aspect = menu.aspect();
        int amount = menu.amount();
        if (amount > 0 && aspect != Aspect.EMPTY) {
            lines.add(AspectDisplay.name(aspect));
            lines.add(AlchemyText.TANK_AMOUNT.text(amount, AlembicBlockEntity.CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(AlchemyText.TANK_EMPTY.text());
        }
        if (menu.isLocked()) {
            lines.add(AlchemyText.ALEMBIC_LOCKED.text(AspectDisplay.name(menu.filter()))
                    .withStyle(ChatFormatting.GOLD));
            lines.add(AlchemyText.ALEMBIC_CLICK_TO_UNLOCK.text().withStyle(ChatFormatting.DARK_GRAY));
        } else if (amount > 0 && aspect != Aspect.EMPTY) {
            lines.add(AlchemyText.ALEMBIC_CLICK_TO_LOCK.text(AspectDisplay.name(aspect))
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(AlchemyText.ALEMBIC_DRAG_TO_LOCK.text().withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        ContainerWidgets.frame(graphics, leftPos + (imageWidth - FRAME_WIDTH) / 2, topPos, FRAME_WIDTH, FRAME_HEIGHT);
        int x = tankX();
        int y = tankY();
        Aspect aspect = menu.aspect();
        boolean holds = menu.amount() > 0 && aspect != Aspect.EMPTY;
        ContainerWidgets.tank(graphics, x, y, menu.getTank(), menu.amount() / (float) AlembicBlockEntity.CAPACITY,
                AthanorScreen.colour(holds ? aspect : menu.filter()));
        if (holds) {
            ContainerWidgets.tankIcon(graphics, x, y, AspectDisplay.icon(aspect), 1);
        } else if (menu.isLocked()) {
            ContainerWidgets.tankIcon(graphics, x, y, AspectDisplay.icon(menu.filter()), GHOST_ALPHA);
        }
        if (menu.isLocked()) {
            int box = ContainerWidgets.TANK_BOX_SIZE - 1;
            graphics.renderOutline(x + 1, y + 1, box - 1, box - 1, LOCKED_EDGE);
        }
        ContainerWidgets.inventory(graphics, leftPos, topPos + FRAME_HEIGHT);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}
}
