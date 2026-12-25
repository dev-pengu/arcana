package io.pengudev.arcana.client.gui.table;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.client.gui.GhostItemRenderer;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.ClientConfig;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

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
    private static final int HEX_SIZE = 16;
    private static final int ASPECT_ICON_SIZE = 12, ASPECT_ICON_INSET = (HEX_SIZE - ASPECT_ICON_SIZE) / 2;
    private static final int ENOUGH_VIS_COLOR = 0x55FF55, SHORT_VIS_COLOR = 0xFF5555;
    private static final float UNPAID_RESULT_ALPHA = 0.5F;
    /** The top left of each primal's hex on the screen, in the order of {@link ArcaneCrafting#PRIMALS}. */
    private static final int[][] HEXES = { { 60, 11 }, { 103, 35 }, { 103, 85 }, { 60, 109 }, { 17, 85 },
            { 17, 35 } };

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
        renderCostTooltip(graphics, mouseX, mouseY);
        renderUnpaidTooltip(graphics, mouseX, mouseY);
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
        GhostItemRenderer.render(graphics, unpaidResult(), leftPos + ArcaneCraftingTableMenu.RESULT_X,
                topPos + ArcaneCraftingTableMenu.RESULT_Y, UNPAID_RESULT_ALPHA);
    }

    private ItemStack unpaidResult() {
        ArcaneRecipe recipe = menu.arcaneRecipe();
        if (recipe == null || minecraft == null || minecraft.level == null || minecraft.player == null ||
                ArcaneCrafting.canPay(minecraft.player, menu.device(), cost(recipe))) {
            return ItemStack.EMPTY;
        }
        return recipe.assemble(menu.getGrid(), minecraft.level.registryAccess());
    }

    private void renderUnpaidTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!isHovering(ArcaneCraftingTableMenu.RESULT_X, ArcaneCraftingTableMenu.RESULT_Y, 16, 16, mouseX,
                mouseY) || !menu.getCarried().isEmpty()) {
            return;
        }
        ItemStack result = unpaidResult();
        if (result.isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(result));
        lines.add(WandText.ARCANE_NOT_ENOUGH_VIS.get().withStyle(ChatFormatting.RED));
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    private void piece(GuiGraphics graphics, int[] piece, int x, int y) {
        graphics.blit(TEXTURE, leftPos + x, topPos + y, piece[0], piece[1], piece[2], piece[3]);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ArcaneRecipe recipe = menu.arcaneRecipe();
        if (recipe == null) {
            return;
        }
        AspectList held = ArcaneCrafting.held(menu.device());
        AspectList costs = cost(recipe);
        boolean free = minecraft != null && minecraft.player != null && minecraft.player.getAbilities().instabuild;
        List<PrimalAspect> primals = ArcaneCrafting.PRIMALS.get();
        for (int i = 0; i < primals.size(); i++) {
            PrimalAspect primal = primals.get(i);
            float cost = costs.get(primal);
            if (cost <= 0) {
                continue;
            }
            int x = HEXES[i][0], y = HEXES[i][1];
            graphics.blit(AspectDisplay.icon(primal), x + ASPECT_ICON_INSET, y + ASPECT_ICON_INSET, 0, 0,
                    ASPECT_ICON_SIZE, ASPECT_ICON_SIZE,
                    ASPECT_ICON_SIZE, ASPECT_ICON_SIZE);
            boolean enough = free || held.get(primal) >= cost;
            String text = amount(cost);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.drawString(font, text, x - 2, y + HEX_SIZE - font.lineHeight + 2,
                    enough ? ENOUGH_VIS_COLOR : SHORT_VIS_COLOR, true);
            graphics.pose().popPose();
        }
    }

    private void renderCostTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        ArcaneRecipe recipe = menu.arcaneRecipe();
        if (recipe == null) {
            return;
        }
        AspectList costs = cost(recipe);
        List<PrimalAspect> primals = ArcaneCrafting.PRIMALS.get();
        for (int i = 0; i < primals.size(); i++) {
            PrimalAspect primal = primals.get(i);
            float cost = costs.get(primal);
            float full = recipe.visCost().get(primal);
            if (cost <= 0 || !isHovering(HEXES[i][0], HEXES[i][1], HEX_SIZE, HEX_SIZE, mouseX, mouseY)) {
                continue;
            }
            Component holds = ArcaneCraftingTableBlockEntity.isCraftingDevice(menu.device()) ?
                    WandText.ARCANE_DEVICE_HOLDS.get(amount(ArcaneCrafting.held(menu.device()).get(primal))) :
                    WandText.ARCANE_NO_DEVICE.get();
            List<Component> lines = new ArrayList<>();
            lines.add(WandText.ARCANE_COST.get(AspectDisplay.name(primal), amount(cost)));
            if (!amount(cost).equals(amount(full))) {
                lines.add(WandText.ARCANE_DISCOUNTED.get(amount(full)).withStyle(ChatFormatting.DARK_AQUA));
            }
            lines.add(holds.copy().withStyle(ChatFormatting.GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
    }

    /** What the recipe costs the player with the device in the table, after its discounts. */
    private AspectList cost(ArcaneRecipe recipe) {
        if (minecraft == null || minecraft.player == null) {
            return recipe.visCost();
        }
        return ArcaneCrafting.cost(minecraft.player, menu.device(), recipe);
    }

    private static String amount(float vis) {
        return vis == Math.floor(vis) ? Integer.toString((int) vis) : String.format("%.1f", vis);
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
