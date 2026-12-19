package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.aspect.item.ItemAspects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An "Aspect Sources" recipe: an item and the aspects it's made of, shown in every recipe viewer as
 * the item centred at the top with its aspects in rows underneath, each above its amount.
 *
 * <p>
 * Items that got their aspects from the same tag entry share one recipe, whose item slot cycles
 * through them.
 *
 * <p>
 * The positions are shared by JEI, REI and EMI so the page looks the same in all three. Every
 * position is relative to the top-left of the recipe area.
 *
 * @param items   the item, or every item in the tag the aspects came from; never empty
 * @param aspects the aspects of each of the items
 * @param tag     the tag the aspects came from, or {@code null} for a single item
 */
public record AspectSource(List<ItemStack> items, AspectList aspects, @Nullable TagKey<Item> tag) {

    /** The id of the "Aspect Sources" category in every viewer. */
    public static final ResourceLocation CATEGORY_ID = Constants.resource("aspect_sources");

    /** Aspects per row. */
    public static final int COLUMNS = 8;
    /** Horizontal space for each aspect. */
    public static final int CELL_WIDTH = 18;
    /** Vertical space for each row: the 16px icon, a 2px gap and a line of text. */
    public static final int CELL_HEIGHT = 28;
    /** Width of the recipe area. */
    public static final int WIDTH = COLUMNS * CELL_WIDTH;
    /** Left edge of the item's 18x18 slot, centred. */
    public static final int ITEM_SLOT_X = (WIDTH - 18) / 2;
    /** Top edge of the item's 18x18 slot. */
    public static final int ITEM_SLOT_Y = 0;
    /** Top of the first row of aspects. */
    public static final int ASPECTS_TOP = 24;
    /** Colour of the amounts, dark grey like vanilla's container labels. */
    public static final int TEXT_COLOR = 0xFF404040;

    /**
     * Returns the recipes for every item with aspects: one per tag entry, covering the items that got
     * their aspects from it, and one per other item. Ordered by the registry position of each
     * recipe's first item.
     */
    public static List<AspectSource> all() {
        // Keyed by tag for items from one tag entry, otherwise by the item itself
        Map<Object, List<ItemStack>> items = new LinkedHashMap<>();
        Map<Object, ItemAspects.Source> sources = new LinkedHashMap<>();
        ItemAspects.all().forEach((item, source) -> {
            Object key = source.tag() != null ? source.tag() : item;
            items.computeIfAbsent(key, k -> new ArrayList<>()).add(new ItemStack(item));
            sources.putIfAbsent(key, source);
        });

        List<AspectSource> recipes = new ArrayList<>();
        sources.forEach((key, source) -> recipes
                .add(new AspectSource(List.copyOf(items.get(key)), source.aspects(), source.tag())));
        return recipes;
    }

    /** Returns the most rows any recipe needs, and at least 1, for viewers with a fixed height. */
    public static int maxRows(List<AspectSource> sources) {
        int rows = 1;
        for (AspectSource source : sources) {
            rows = Math.max(rows, source.rows());
        }
        return rows;
    }

    /** Returns the height of a recipe with this many rows of aspects. */
    public static int height(int rows) {
        return ASPECTS_TOP + rows * CELL_HEIGHT;
    }

    /**
     * Returns a unique id for this recipe, e.g. {@code arcana:aspect_sources/minecraft/iron_ingot}
     * for an item, or {@code arcana:aspect_sources/tag/minecraft/logs} for a tag.
     */
    public ResourceLocation recipeId() {
        ResourceLocation id = tag != null ? tag.location() : BuiltInRegistries.ITEM.getKey(items.get(0).getItem());
        return Constants.resource(
                CATEGORY_ID.getPath() + (tag != null ? "/tag/" : "/") + id.getNamespace() + "/" + id.getPath());
    }

    /** Returns the aspects as stacks, in display order. */
    public List<AspectStack> stacks() {
        return aspects.stacks();
    }

    /** Returns how many rows of aspects this recipe needs. */
    public int rows() {
        return Math.max(1, (aspects.size() + COLUMNS - 1) / COLUMNS);
    }

    /** Returns the left edge of the 16x16 icon of aspect {@code index}. Each row is centred. */
    public int aspectX(int index) {
        int row = index / COLUMNS;
        int inRow = Math.min(COLUMNS, aspects.size() - row * COLUMNS);
        int rowStart = (WIDTH - inRow * CELL_WIDTH) / 2;
        return rowStart + (index % COLUMNS) * CELL_WIDTH + 1;
    }

    /** Returns the top edge of the 16x16 icon of aspect {@code index}. */
    public int aspectY(int index) {
        return ASPECTS_TOP + (index / COLUMNS) * CELL_HEIGHT;
    }

    /** Returns the amount label of aspect {@code index}, or nothing if the aspect is hidden. */
    public Component amountText(int index) {
        AspectStack stack = stacks().get(index);
        if (!RecipeViewerAspects.isShown(stack.getAspect())) {
            return Component.empty();
        }
        return Component.literal(RecipeViewerAspects.formatAmount(stack.getAmount()));
    }

    /** Returns the left edge of the amount label of aspect {@code index}, centred under its icon. */
    public int amountX(int index) {
        Font font = Minecraft.getInstance().font;
        return aspectX(index) + RecipeViewerAspects.SIZE / 2 - font.width(amountText(index)) / 2;
    }

    /** Returns the top edge of the amount label of aspect {@code index}. */
    public int amountY(int index) {
        return aspectY(index) + RecipeViewerAspects.SIZE + 2;
    }

    /** Draws every amount label, for viewers that draw text themselves. */
    public void drawAmounts(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < aspects.size(); i++) {
            graphics.drawString(font, amountText(i), amountX(i), amountY(i), TEXT_COLOR, false);
        }
    }
}
