package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerText;

import net.minecraft.network.chat.Component;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;

import java.util.ArrayList;
import java.util.List;

/** REI's arcane crafting category, on the arcane crafting backdrop; see {@link ArcaneRecipeView}. */
public class ArcaneCraftingCategory implements DisplayCategory<ArcaneCraftingDisplay> {

    private static final int PADDING = 4;

    @Override
    public CategoryIdentifier<? extends ArcaneCraftingDisplay> getCategoryIdentifier() {
        return ArcaneCraftingDisplay.CATEGORY;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.ARCANE_CRAFTING.text();
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
    }

    @Override
    public int getDisplayWidth(ArcaneCraftingDisplay display) {
        return ArcaneRecipeView.WIDTH + 2 * PADDING;
    }

    @Override
    public int getDisplayHeight() {
        return ArcaneRecipeView.HEIGHT + 2 * PADDING;
    }

    @Override
    public List<Widget> setupDisplay(ArcaneCraftingDisplay display, Rectangle bounds) {
        ArcaneRecipeView view = display.view();
        int left = bounds.x + PADDING;
        int top = bounds.y + PADDING;

        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
            graphics.pose().pushPose();
            graphics.pose().translate(left, top, 0);
            view.drawBackground(graphics);
            graphics.pose().popPose();
        }));
        for (int i = 0; i < view.grid().size(); i++) {
            widgets.add(Widgets.createSlot(new Point(left + ArcaneRecipeView.gridX(i), top + ArcaneRecipeView.gridY(i)))
                    .entries(display.getInputEntries().get(i))
                    .markInput()
                    .disableBackground());
        }
        widgets.add(Widgets.createSlot(new Point(left + ArcaneRecipeView.RESULT_X, top + ArcaneRecipeView.RESULT_Y))
                .entries(display.getOutputEntries().get(0))
                .markOutput()
                .disableBackground());
        if (view.shapeless()) {
            widgets.add(Widgets.createShapelessIcon(new Point(left + ArcaneRecipeView.SHAPELESS_X,
                    top + ArcaneRecipeView.SHAPELESS_Y)));
        }
        for (int i = 0; i < view.vis().size(); i++) {
            widgets.add(Widgets.createSlot(new Point(left + view.visX(i), top + view.visY(i)))
                    .entries(display.getInputEntries().get(view.grid().size() + i))
                    .markInput()
                    .disableBackground());
            widgets.add(Widgets.withTranslate(Widgets.createLabel(
                    new Point(left + view.amountX(i), top + view.amountY(i)), view.amountText(i))
                    .leftAligned()
                    .shadow()
                    .color(ArcaneRecipeView.AMOUNT_COLOR), 0, 0, 200));
        }
        return widgets;
    }
}
