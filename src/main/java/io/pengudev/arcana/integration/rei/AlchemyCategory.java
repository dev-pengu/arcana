package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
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

/** REI's alchemy category, on the crucible backdrop; see {@link AlchemyRecipeView}. */
public class AlchemyCategory implements DisplayCategory<AlchemyDisplay> {

    private static final int PADDING = 4;

    @Override
    public CategoryIdentifier<? extends AlchemyDisplay> getCategoryIdentifier() {
        return AlchemyDisplay.CATEGORY;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.ALCHEMY.text();
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(ArcanaBlocks.CRUCIBLE.get());
    }

    @Override
    public int getDisplayWidth(AlchemyDisplay display) {
        return AlchemyRecipeView.WIDTH + 2 * PADDING;
    }

    @Override
    public int getDisplayHeight() {
        return AlchemyRecipeView.HEIGHT + 2 * PADDING;
    }

    @Override
    public List<Widget> setupDisplay(AlchemyDisplay display, Rectangle bounds) {
        AlchemyRecipeView view = display.view();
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
        int input = 0;
        if (!view.locked()) {
            widgets.add(Widgets.createSlot(new Point(left + AlchemyRecipeView.CATALYST_X,
                    top + AlchemyRecipeView.CATALYST_Y))
                    .entries(display.getInputEntries().get(input++))
                    .markInput()
                    .disableBackground());
        }
        widgets.add(Widgets.createSlot(new Point(left + AlchemyRecipeView.RESULT_X, top + AlchemyRecipeView.RESULT_Y))
                .entries(display.getOutputEntries().get(0))
                .markOutput()
                .disableBackground());
        for (int i = 0; i < view.aspects().size(); i++) {
            widgets.add(Widgets.createSlot(new Point(left + view.aspectX(i), top + view.aspectY(i)))
                    .entries(display.getInputEntries().get(input + i))
                    .markInput()
                    .disableBackground());
            widgets.add(Widgets.withTranslate(Widgets.createLabel(
                    new Point(left + view.amountX(i), top + view.amountY(i)), view.amountText(i))
                    .leftAligned()
                    .shadow()
                    .color(AlchemyRecipeView.AMOUNT_COLOR), 0, 0, 200));
        }
        return widgets;
    }
}
