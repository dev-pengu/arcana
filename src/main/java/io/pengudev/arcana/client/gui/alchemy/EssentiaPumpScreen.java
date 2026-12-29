package io.pengudev.arcana.client.gui.alchemy;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.gui.ContainerWidgets;
import io.pengudev.arcana.client.gui.GhostItemRenderer;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.menu.EssentiaPumpMenu;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPumpScreen extends AbstractContainerScreen<EssentiaPumpMenu> {

    private static final ResourceLocation GHOST_CRYSTAL = Constants.resource(
            "textures/item/crystals/crystal_crystal.png");
    private static final float GHOST_ALPHA = 0.35F;
    private static final int LABEL = 0xE0C8B0;
    private static final int LABEL_Y = 7;
    private static final int FLOW_Y = EssentiaPumpMenu.WIDGET_Y + ContainerWidgets.ITEM_SLOT_HEIGHT + 4;
    private static final int MAX_FLOW_Y = FLOW_Y + 10;

    private final ItemStack ghostFilter = new ItemStack(ArcanaItems.ARCANIUM_FILTER.get());

    public EssentiaPumpScreen(EssentiaPumpMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = ContainerWidgets.INVENTORY_WIDTH;
        imageHeight = EssentiaPumpMenu.FRAME_HEIGHT + ContainerWidgets.INVENTORY_HEIGHT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        ContainerWidgets.frame(graphics, leftPos, topPos, imageWidth, EssentiaPumpMenu.FRAME_HEIGHT);
        ContainerWidgets.inventory(graphics, leftPos, topPos + EssentiaPumpMenu.FRAME_HEIGHT);
        ContainerWidgets.itemSlot(graphics, leftPos + EssentiaPumpMenu.ASPECT_WIDGET_X,
                topPos + EssentiaPumpMenu.WIDGET_Y);
        ContainerWidgets.itemSlot(graphics, leftPos + EssentiaPumpMenu.FILTER_WIDGET_X,
                topPos + EssentiaPumpMenu.WIDGET_Y);

        Slot aspect = menu.slots.get(0);
        if (!aspect.hasItem()) {
            ContainerWidgets.ghostSprite(graphics, GHOST_CRYSTAL, leftPos + aspect.x, topPos + aspect.y, GHOST_ALPHA);
        }
        Slot filter = menu.slots.get(1);
        if (!filter.hasItem()) {
            GhostItemRenderer.render(graphics, ghostFilter, leftPos + filter.x, topPos + filter.y, GHOST_ALPHA);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        centred(graphics, AlchemyText.PUMP_ASPECT.text(), EssentiaPumpMenu.FILTER_X + 8, LABEL_Y);
        centred(graphics, AlchemyText.PUMP_FILTER.text(), EssentiaPumpMenu.UPGRADE_X + 8, LABEL_Y);
        centred(graphics, AlchemyText.PUMP_FLOW.text(rate(menu.flowTenths())), imageWidth / 2, FLOW_Y);
        centred(graphics, AlchemyText.PUMP_MAX_FLOW.text(rate(menu.maxFlowTenths())), imageWidth / 2, MAX_FLOW_Y);
    }

    private static String rate(int tenths) {
        return tenths % 10 == 0 ? Integer.toString(tenths / 10) : tenths / 10 + "." + tenths % 10;
    }

    private void centred(GuiGraphics graphics, Component text, int centreX, int y) {
        graphics.drawString(font, text, centreX - font.width(text) / 2, y, LABEL, false);
    }
}
