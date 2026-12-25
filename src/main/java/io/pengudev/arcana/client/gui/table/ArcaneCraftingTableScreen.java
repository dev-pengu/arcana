package io.pengudev.arcana.client.gui.table;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.ClientConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcaneCraftingTableScreen extends AbstractContainerScreen<ArcaneCraftingTableMenu>
                                       implements RecipeUpdateListener {

    private static final ResourceLocation TEXTURE = Constants.resource(
            "textures/gui/container/arcaneworkbench.png");

    // Pieces of the texture: u, v, width, height.
    private static final int[] PANEL = { 5, 4, 136, 136 };
    private static final int[] DEVICE_FRAME = { 151, 9, 34, 34 };
    private static final int[] RESULT_FRAME = { 149, 53, 38, 38 };
    private static final int[] INVENTORY = { 8, 144, 176, 89 };
    private static final int[] BOOK_BUTTON = { 193, 17, 20, 20 };
    private static final int BOOK_HOVER_OFFSET = 21;

    private static final int DEVICE_FRAME_X = ArcaneCraftingTableMenu.DEVICE_X - 9,
            DEVICE_FRAME_Y = ArcaneCraftingTableMenu.DEVICE_Y - 9;
    private static final int RESULT_FRAME_X = ArcaneCraftingTableMenu.RESULT_X - 11,
            RESULT_FRAME_Y = ArcaneCraftingTableMenu.RESULT_Y - 11;
    private static final int INVENTORY_Y = ArcaneCraftingTableMenu.INVENTORY_Y - 7;
    private static final int BOOK_X = 150, BOOK_Y = 100;

    private final RecipeBookComponent recipeBook = new RecipeBookComponent();
    private boolean useRecipeBook;
    private boolean widthTooNarrow;
    private @Nullable ImageButton bookButton;

    public ArcaneCraftingTableScreen(ArcaneCraftingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 180;
        imageHeight = INVENTORY_Y + INVENTORY[3];
    }

    @Override
    protected void init() {
        super.init();
        useRecipeBook = ConfigModules.get(ClientConfig.class).arcaneTableRecipeBook;
        bookButton = null;
        if (!useRecipeBook) {
            return;
        }
        widthTooNarrow = width < 379;
        recipeBook.init(width, height, minecraft, widthTooNarrow, menu);
        leftPos = recipeBook.updateScreenPosition(width, imageWidth);
        bookButton = addRenderableWidget(new ImageButton(leftPos + BOOK_X, topPos + BOOK_Y, BOOK_BUTTON[2],
                BOOK_BUTTON[3], BOOK_BUTTON[0], BOOK_BUTTON[1], BOOK_HOVER_OFFSET, TEXTURE, button -> {
                    recipeBook.toggleVisibility();
                    leftPos = recipeBook.updateScreenPosition(width, imageWidth);
                    button.setPosition(leftPos + BOOK_X, topPos + BOOK_Y);
                }));
        addWidget(recipeBook);
        setInitialFocus(recipeBook);
    }

    private boolean bookOpen() {
        return useRecipeBook && recipeBook.isVisible();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (useRecipeBook) {
            recipeBook.tick();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        if (bookOpen() && widthTooNarrow) {
            renderBg(graphics, partialTick, mouseX, mouseY);
            recipeBook.render(graphics, mouseX, mouseY, partialTick);
        } else {
            if (useRecipeBook) {
                recipeBook.render(graphics, mouseX, mouseY, partialTick);
            }
            super.render(graphics, mouseX, mouseY, partialTick);
            if (useRecipeBook) {
                recipeBook.renderGhostRecipe(graphics, leftPos, topPos, true, partialTick);
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
        if (useRecipeBook) {
            recipeBook.renderTooltip(graphics, leftPos, topPos, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        piece(graphics, PANEL, 0, 0);
        piece(graphics, DEVICE_FRAME, DEVICE_FRAME_X, DEVICE_FRAME_Y);
        piece(graphics, RESULT_FRAME, RESULT_FRAME_X, RESULT_FRAME_Y);
        piece(graphics, INVENTORY, 0, INVENTORY_Y);
    }

    private void piece(GuiGraphics graphics, int[] piece, int x, int y) {
        graphics.blit(TEXTURE, leftPos + x, topPos + y, piece[0], piece[1], piece[2], piece[3]);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // The panel's art has no room for the title or the inventory label.
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return (!widthTooNarrow || !bookOpen()) && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (useRecipeBook && recipeBook.mouseClicked(mouseX, mouseY, button)) {
            setFocused(recipeBook);
            return true;
        }
        return widthTooNarrow && bookOpen() || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        boolean outside = mouseX < left || mouseY < top || mouseX >= left + imageWidth ||
                mouseY >= top + imageHeight;
        return useRecipeBook ? recipeBook.hasClickedOutside(mouseX, mouseY, leftPos, topPos, imageWidth,
                imageHeight, button) && outside : outside;
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
        super.slotClicked(slot, slotId, button, type);
        if (useRecipeBook) {
            recipeBook.slotClicked(slot);
        }
    }

    @Override
    public void recipesUpdated() {
        if (useRecipeBook) {
            recipeBook.recipesUpdated();
        }
    }

    @Override
    public RecipeBookComponent getRecipeBookComponent() {
        return recipeBook;
    }
}
