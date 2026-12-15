package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerText;

import net.minecraft.network.chat.Component;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryStack;

import java.util.ArrayList;
import java.util.List;

/** REI's "Aspect Sources" category: an item, and the aspects it's made of underneath. */
public class AspectSourceCategory implements DisplayCategory<AspectSourceDisplay> {

    /** Space between the recipe's border and its contents. */
    private static final int PADDING = 4;
    /** Amount colour in REI's dark mode. */
    private static final int DARK_TEXT_COLOR = 0xFFBBBBBB;

    private final int rows;

    /**
     * @param rows rows of aspects to make room for; REI categories have a single fixed height
     */
    public AspectSourceCategory(int rows) {
        this.rows = rows;
    }

    @Override
    public CategoryIdentifier<? extends AspectSourceDisplay> getCategoryIdentifier() {
        return AspectSourceDisplay.CATEGORY;
    }

    @Override
    public Component getTitle() {
        return RecipeViewerText.ASPECT_SOURCES.text();
    }

    @Override
    public Renderer getIcon() {
        return EntryStack.of(AspectEntryDefinition.TYPE, RecipeViewerAspects.categoryIcon());
    }

    @Override
    public int getDisplayWidth(AspectSourceDisplay display) {
        return AspectSource.WIDTH + 2 * PADDING;
    }

    @Override
    public int getDisplayHeight() {
        return AspectSource.height(rows) + 2 * PADDING;
    }

    @Override
    public List<Widget> setupDisplay(AspectSourceDisplay display, Rectangle bounds) {
        AspectSource source = display.source();
        int left = bounds.x + PADDING;
        int top = bounds.y + PADDING;

        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        // REI slots take the position of the 16x16 entry and draw their 18x18 background around it
        widgets.add(
                Widgets.createSlot(new Point(left + AspectSource.ITEM_SLOT_X + 1, top + AspectSource.ITEM_SLOT_Y + 1))
                        .entries(display.getInputEntries().get(0))
                        .markInput());

        for (int i = 0; i < source.aspects().size(); i++) {
            widgets.add(Widgets.createSlot(new Point(left + source.aspectX(i), top + source.aspectY(i)))
                    .entries(display.getOutputEntries().get(i))
                    .markOutput()
                    .disableBackground());
            widgets.add(Widgets.createLabel(
                    new Point(left + source.aspectX(i) + RecipeViewerAspects.SIZE / 2, top + source.amountY(i)),
                    source.amountText(i))
                    .centered()
                    .noShadow()
                    .color(AspectSource.TEXT_COLOR, DARK_TEXT_COLOR));
        }
        return widgets;
    }
}
