package io.pengudev.arcana.integration.recipeviewer;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.recipe.AlchemyRecipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;

/**
 * An alchemy recipe as every recipe viewer shows it, on the {@link #BACKDROP_TEXTURE} backdrop: the catalyst left of
 * the arrow curving down into the crucible, to throw it in; the aspects it needs inside the pot, as full colour
 * aspect icons with their amounts at the bottom left; and the result in its slot beside the pot.
 *
 * <p>
 * The positions are shared by JEI, REI and EMI so the recipe looks the same in all three. Every position is relative
 * to the top-left of the recipe area, and is the top-left of a 16x16 item or icon. As with
 * {@link ArcaneRecipeView}, a player who lacks the recipe's knowledge sees it {@linkplain #locked() locked}.
 *
 * @param recipe   the recipe
 * @param catalyst the item to throw in
 * @param result   what it makes
 * @param aspects  the aspects it needs, in the recipe's order
 * @param locked   whether this is the recipe as shown before it's researched: only the result, and the research that
 *                 unlocks it
 */
public record AlchemyRecipeView(AlchemyRecipe recipe, Ingredient catalyst, ItemStack result,
                                List<AspectStack> aspects, boolean locked) {

    /** The id of the alchemy category in every viewer. */
    public static final ResourceLocation CATEGORY_ID = Constants.resource("alchemy");

    public static final ResourceLocation BACKDROP_TEXTURE = Constants.resource("textures/gui/compat/alchemy.png");
    public static final int BACKDROP_TEXTURE_SIZE = 256;
    public static final int WIDTH = 132;
    public static final int HEIGHT = 78;

    /** Left of the arrow's tail, at the top of the backdrop. */
    public static final int CATALYST_X = 16;
    public static final int CATALYST_Y = 1;
    public static final int RESULT_X = 109;
    public static final int RESULT_Y = 31;
    private static final int RESULT_FRAME_INSET = 3;
    private static final int RESULT_FRAME_SIZE = 22;

    // The inside of the pot, in the backdrop
    private static final int POT_CENTER_X = 68;
    private static final int POT_CENTER_Y = 46;
    private static final int ASPECTS_PER_ROW = 3;
    private static final int ASPECT_GAP = 2;

    private static final int LOCKED_TEXT_WIDTH = 96;
    private static final int LOCKED_TEXT_CENTER = 52;
    private static final int LOCKED_TEXT_COLOR = 0xFF404040;
    public static final int AMOUNT_COLOR = 0xFFFFFFFF;

    /**
     * Returns every alchemy recipe, in the recipe manager's order, each followed by its {@linkplain #asLocked() locked}
     * form if it needs knowledge. Each viewer shows one of the two, by {@link #isShown()}.
     */
    public static List<AlchemyRecipeView> all(RecipeManager recipes, RegistryAccess registries) {
        List<AlchemyRecipeView> views = new ArrayList<>();
        for (AlchemyRecipe recipe : recipes.getAllRecipesFor(ArcanaRecipes.ALCHEMY.get())) {
            AlchemyRecipeView view = of(recipe, registries);
            views.add(view);
            if (!recipe.knowledge().isEmpty()) {
                views.add(view.asLocked());
            }
        }
        return views;
    }

    /** Returns how a recipe is shown. */
    public static AlchemyRecipeView of(AlchemyRecipe recipe, RegistryAccess registries) {
        return new AlchemyRecipeView(recipe, recipe.catalyst(), recipe.getResultItem(registries),
                recipe.aspects().stacks(), false);
    }

    /** Returns the recipe as shown before it's researched: only its result, and the research that unlocks it. */
    public AlchemyRecipeView asLocked() {
        return new AlchemyRecipeView(recipe, Ingredient.EMPTY, result, List.of(), true);
    }

    /** Whether the viewers show this form to the player on this client; see {@link ArcaneRecipeView#isShown()}. */
    public boolean isShown() {
        return RecipeViewerKnowledge.knows(recipe) != locked;
    }

    /** The id of this form of the recipe: the recipe's own, or one made from it for the locked form. */
    public ResourceLocation id() {
        ResourceLocation id = recipe.getId();
        return locked ? Constants.resource("/locked/" + id.getNamespace() + "/" + id.getPath()) : id;
    }

    /**
     * The left of aspect {@code index}'s icon: in rows of three, each row centred in the pot.
     */
    public int aspectX(int index) {
        int row = index / ASPECTS_PER_ROW;
        int inRow = Math.min(ASPECTS_PER_ROW, aspects.size() - row * ASPECTS_PER_ROW);
        int rowWidth = inRow * RecipeViewerAspects.SIZE + (inRow - 1) * ASPECT_GAP;
        return POT_CENTER_X - rowWidth / 2 + index % ASPECTS_PER_ROW * (RecipeViewerAspects.SIZE + ASPECT_GAP);
    }

    /** The top of aspect {@code index}'s icon: the rows centred down the pot. */
    public int aspectY(int index) {
        int rows = (aspects.size() + ASPECTS_PER_ROW - 1) / ASPECTS_PER_ROW;
        int height = rows * RecipeViewerAspects.SIZE + (rows - 1) * ASPECT_GAP;
        return POT_CENTER_Y - height / 2 + index / ASPECTS_PER_ROW * (RecipeViewerAspects.SIZE + ASPECT_GAP);
    }

    /** The amount label of aspect {@code index}. */
    public Component amountText(int index) {
        return Component.literal(RecipeViewerAspects.formatAmount(aspects.get(index).getAmount()));
    }

    /** The left of the amount label of aspect {@code index}, at its icon's bottom left. */
    public int amountX(int index) {
        return aspectX(index) - 1;
    }

    /** The top of the amount label of aspect {@code index}, over the bottom of its icon. */
    public int amountY(int index) {
        return aspectY(index) + RecipeViewerAspects.SIZE - Minecraft.getInstance().font.lineHeight + 2;
    }

    /** Draws this form's background, for viewers that draw it themselves: the backdrop, or the locked message. */
    public void drawBackground(GuiGraphics graphics) {
        if (locked) {
            drawLocked(graphics);
        } else {
            drawBackdrop(graphics);
        }
    }

    /** Draws the result's slot from the backdrop, and beside it which research unlocks the recipe, and where. */
    private void drawLocked(GuiGraphics graphics) {
        graphics.blit(BACKDROP_TEXTURE, RESULT_X - RESULT_FRAME_INSET, RESULT_Y - RESULT_FRAME_INSET,
                RESULT_X - RESULT_FRAME_INSET, RESULT_Y - RESULT_FRAME_INSET, RESULT_FRAME_SIZE, RESULT_FRAME_SIZE,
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
        graphics.blit(BACKDROP_TEXTURE, 0, 0, 0, 0, WIDTH, HEIGHT, BACKDROP_TEXTURE_SIZE, BACKDROP_TEXTURE_SIZE);
    }

    /** Draws every amount label, above the icons, for viewers that draw text themselves. */
    public void drawAmounts(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        for (int i = 0; i < aspects.size(); i++) {
            graphics.drawString(font, amountText(i), amountX(i), amountY(i), AMOUNT_COLOR, true);
        }
        graphics.pose().popPose();
    }
}
