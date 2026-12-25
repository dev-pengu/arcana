package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.recipe.ArcaneRecipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.crafting.IShapedRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An arcane crafting recipe as every recipe viewer shows it, on the {@link #BACKDROP_TEXTURE} backdrop, laid out as the
 * arcane crafting table is: the 3x3 grid in the rune circle, the result beside it, and each primal's vis cost as
 * its full colour aspect icon on its hex around the circle, with the amount at the icon's bottom left.
 *
 * <p>
 * The positions are shared by JEI, REI and EMI so the recipe looks the same in all three. Every position is
 * relative to the top-left of the recipe area, and is the top-left of a 16x16 item or icon.
 *
 * <p>
 * Until a player has all the knowledge a recipe needs, they see it {@linkplain #locked() locked}: only its
 * result, and the research that unlocks it. Each viewer has both forms and shows one, by {@link #isShown()}; its
 * plugin refreshes which with {@link RecipeViewerKnowledge}.
 *
 * @param recipe    the recipe
 * @param grid      the nine cells of the grid, left to right then top to bottom; empty ingredients for none
 * @param result    what it makes
 * @param vis       the vis it costs, in the arcane crafting table's order
 * @param shapeless whether the items can go anywhere in the grid
 * @param locked    whether this is the recipe as shown before it's researched: only the result, and the research
 *                  that unlocks it; the grid and the vis are hidden
 */
public record ArcaneRecipeView(ArcaneRecipe recipe, List<Ingredient> grid, ItemStack result, List<AspectStack> vis,
                               boolean shapeless, boolean locked) {

    /** The id of the arcane crafting category in every viewer. */
    public static final ResourceLocation CATEGORY_ID = Constants.resource("arcane_crafting");

    public static final int GRID_SIZE = 9;

    public static final ResourceLocation BACKDROP_TEXTURE = Constants.resource("textures/gui/compat/arcanew.png");
    public static final int BACKDROP_TEXTURE_SIZE = 256;
    public static final int WIDTH = 130;
    public static final int HEIGHT = 130;

    private static final int GRID_X = 23;
    private static final int GRID_Y = 34;
    private static final int GRID_STEP = 23;
    public static final int RESULT_X = 108;
    public static final int RESULT_Y = 57;
    public static final int SHAPELESS_X = 109;
    public static final int SHAPELESS_Y = 36;
    /**
     * The top left of each primal's 16x16 hex, in {@link ArcaneCrafting#PRIMALS}'s order, clockwise from the top
     * as at the arcane crafting table: air, water, order, chaos, earth, fire.
     */
    private static final int[][] HEXES = { { 46, 8 }, { 89, 32 }, { 89, 82 }, { 46, 106 }, { 3, 82 }, { 3, 32 } };
    private static final int RESULT_FRAME_INSET = 4;
    private static final int RESULT_FRAME_SIZE = 16 + 2 * RESULT_FRAME_INSET;
    private static final int LOCKED_TEXT_WIDTH = 96;
    private static final int LOCKED_TEXT_CENTER = 52;
    private static final int LOCKED_TEXT_COLOR = 0xFF404040;
    public static final int AMOUNT_COLOR = 0xFFFFFFFF;

    /**
     * Returns every arcane recipe, in the recipe manager's order, each followed by its {@linkplain #asLocked() locked}
     * form if it needs knowledge. Each viewer shows one of the two, by {@link #isShown()}.
     */
    public static List<ArcaneRecipeView> all(RecipeManager recipes, RegistryAccess registries) {
        List<ArcaneRecipeView> views = new ArrayList<>();
        for (ArcaneRecipe recipe : recipes.getAllRecipesFor(ArcanaRecipes.ARCANE_CRAFTING.get())) {
            ArcaneRecipeView view = of(recipe, registries);
            views.add(view);
            if (!recipe.knowledge().isEmpty()) {
                views.add(view.asLocked());
            }
        }
        return views;
    }

    /** Returns how a recipe is shown. */
    public static ArcaneRecipeView of(ArcaneRecipe recipe, RegistryAccess registries) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        List<Ingredient> grid = new ArrayList<>(Collections.nCopies(GRID_SIZE, Ingredient.EMPTY));
        int columns = recipe instanceof IShapedRecipe<?> shaped ? shaped.getRecipeWidth() : 3;
        for (int i = 0; i < ingredients.size() && i < GRID_SIZE; i++) {
            grid.set(i / columns * 3 + i % columns, ingredients.get(i));
        }
        List<AspectStack> vis = ArcaneCrafting.PRIMALS.get().stream()
                .filter(primal -> recipe.visCost().get(primal) > 0)
                .map(primal -> new AspectStack(primal, recipe.visCost().get(primal)))
                .toList();
        return new ArcaneRecipeView(recipe, List.copyOf(grid), recipe.getResultItem(registries), vis,
                !(recipe instanceof IShapedRecipe<?>), false);
    }

    /** Returns the recipe as shown before it's researched: only its result, and the research that unlocks it. */
    public ArcaneRecipeView asLocked() {
        return new ArcaneRecipeView(recipe, List.of(), result, List.of(), false, true);
    }

    /**
     * Whether the viewers show this form of the recipe to the player on this client: the full recipe once they have
     * its knowledge, the locked one until then.
     */
    public boolean isShown() {
        return RecipeViewerKnowledge.knows(recipe) != locked;
    }

    /** The id of this form of the recipe: the recipe's own, or one made from it for the locked form. */
    public ResourceLocation id() {
        ResourceLocation id = recipe.getId();
        return locked ? Constants.resource("/locked/" + id.getNamespace() + "/" + id.getPath()) : id;
    }

    /** The left of the item in grid cell {@code index}. */
    public static int gridX(int index) {
        return GRID_X + index % 3 * GRID_STEP;
    }

    /** The top of the item in grid cell {@code index}. */
    public static int gridY(int index) {
        return GRID_Y + index / 3 * GRID_STEP;
    }

    /** The left of the 16x16 icon of aspect {@code index}: its primal's hex. */
    public int visX(int index) {
        return hex(index)[0];
    }

    /** The top of the 16x16 icon of aspect {@code index}: its primal's hex. */
    public int visY(int index) {
        return hex(index)[1];
    }

    private int[] hex(int index) {
        int primal = ArcaneCrafting.PRIMALS.get().indexOf(vis.get(index).getAspect());
        return HEXES[Math.max(0, primal)];
    }

    /** The amount label of aspect {@code index}. */
    public Component amountText(int index) {
        return Component.literal(RecipeViewerAspects.formatAmount(vis.get(index).getAmount()));
    }

    /** The left of the amount label of aspect {@code index}, a little left of its icon, as at the table. */
    public int amountX(int index) {
        return visX(index) - 2;
    }

    /** The top of the amount label of aspect {@code index}, over the bottom of its icon. */
    public int amountY(int index) {
        return visY(index) + RecipeViewerAspects.SIZE - Minecraft.getInstance().font.lineHeight + 2;
    }

    /** Draws this form's background, for viewers that draw it themselves: the backdrop, or the locked message. */
    public void drawBackground(GuiGraphics graphics) {
        if (locked) {
            drawLocked(graphics);
        } else {
            drawBackdrop(graphics);
        }
    }

    /**
     * Draws the locked form: the result's frame from the backdrop, and beside it which research unlocks the recipe
     * and the arcanum tab it's in, centred in the space the grid takes.
     */
    private void drawLocked(GuiGraphics graphics) {
        graphics.blit(BACKDROP_TEXTURE, RESULT_X - RESULT_FRAME_INSET, RESULT_Y - RESULT_FRAME_INSET, RESULT_X -
                RESULT_FRAME_INSET, RESULT_Y - RESULT_FRAME_INSET, RESULT_FRAME_SIZE, RESULT_FRAME_SIZE,
                BACKDROP_TEXTURE_SIZE, BACKDROP_TEXTURE_SIZE);
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(RecipeViewerText.REQUIRES_RESEARCH.text(),
                LOCKED_TEXT_WIDTH));
        for (RecipeViewerKnowledge.MissingResearch research : RecipeViewerKnowledge.missingResearch(recipe)) {
            lines.addAll(font.split(research.name().copy().withStyle(ChatFormatting.DARK_PURPLE),
                    LOCKED_TEXT_WIDTH));
            if (research.tab() != null) {
                lines.addAll(font.split(RecipeViewerText.RESEARCH_TAB.text(research.tab())
                        .withStyle(ChatFormatting.ITALIC), LOCKED_TEXT_WIDTH));
            }
        }
        int top = (HEIGHT - lines.size() * font.lineHeight) / 2;
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            graphics.drawString(font, line, LOCKED_TEXT_CENTER - font.width(line) / 2, top + i * font.lineHeight,
                    LOCKED_TEXT_COLOR, false);
        }
    }

    /** Draws the backdrop, for viewers that draw it themselves. */
    public static void drawBackdrop(GuiGraphics graphics) {
        graphics.blit(BACKDROP_TEXTURE, 0, 0, 0, 0, WIDTH, HEIGHT, BACKDROP_TEXTURE_SIZE,
                BACKDROP_TEXTURE_SIZE);
    }

    /** Draws every amount label, above the icons, for viewers that draw text themselves. */
    public void drawAmounts(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        for (int i = 0; i < vis.size(); i++) {
            graphics.drawString(font, amountText(i), amountX(i), amountY(i), AMOUNT_COLOR, true);
        }
        graphics.pose().popPose();
    }
}
